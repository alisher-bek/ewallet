package uz.ewallet.wallet.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.ewallet.wallet.client.AuthServiceClient;
import uz.ewallet.wallet.dto.WalletResponse;
import uz.ewallet.wallet.entity.TransactionType;
import uz.ewallet.wallet.entity.Wallet;
import uz.ewallet.wallet.entity.WalletTransaction;
import uz.ewallet.wallet.event.WalletTopupCompletedEvent;
import uz.ewallet.wallet.event.WalletTransferCompletedEvent;
import uz.ewallet.wallet.event.publisher.WalletEventPublisher;
import uz.ewallet.wallet.exception.InsufficientBalanceException;
import uz.ewallet.wallet.exception.SelfTransferException;
import uz.ewallet.wallet.exception.WalletNotFoundException;
import uz.ewallet.wallet.repository.WalletRepository;
import uz.ewallet.wallet.repository.WalletTransactionRepository;

/**
 * Balansga tegadigan barcha yozish amallari (topup, transfer) FAQAT shu yerda,
 * alohida Spring bean'da joylashgan — @Transactional metodlar proxy orqali chaqirilishi
 * uchun (self-invocation bilan @Transactional ishlamasligining oldini olish uchun
 * bu logika ataylab WalletService/TransferService'dan ajratilgan).
 *
 * Barcha yozish amallari SELECT ... FOR UPDATE (pessimistic lock) bilan boshlanadi,
 * shu orqali bitta hamyonga parallel kelgan so'rovlar DB darajasida navbatlashadi.
 */
@Service
@RequiredArgsConstructor
public class WalletLedgerService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final WalletEventPublisher walletEventPublisher;
    private final AuthServiceClient authServiceClient;

    @Transactional
    public WalletResponse topup(Long userId, long amount) {
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId));

        wallet.credit(amount);
        walletRepository.save(wallet);

        walletTransactionRepository.save(WalletTransaction.builder()
                .walletId(wallet.getId())
                .type(TransactionType.TOPUP)
                .amount(amount)
                .balanceAfter(wallet.getBalance())
                .description("Hamyonni to'ldirish")
                .build());

        walletEventPublisher.publishTopupCompleted(
                WalletTopupCompletedEvent.of(wallet.getId(), userId, amount, wallet.getBalance()));

        return new WalletResponse(wallet.getId(), wallet.getUserId(), wallet.getBalance());
    }

    public record TransferResult(Long fromWalletId, Long toWalletId, Long amount, Long fromBalanceAfter) {
    }

    @Transactional
    public TransferResult transfer(Long fromUserId, String toEmail, long amount) {
        Long toUserId = authServiceClient.resolveUserIdByEmail(toEmail);

        if (toUserId.equals(fromUserId)) {
            throw new SelfTransferException();
        }

        // Deadlock oldini olish uchun HAR DOIM kichikroq userId'ga tegishli hamyon
        // birinchi bo'lib qulflanadi — transfer yo'nalishidan qat'i nazar. Shu tufayli
        // A->B va B->A bir vaqtda amalga oshsa ham, ikkala tranzaksiya bir xil tartibda
        // qulf so'raydi va bir-birini abadiy kutib qolmaydi.
        Long firstUserId = Math.min(fromUserId, toUserId);
        Long secondUserId = Math.max(fromUserId, toUserId);

        Wallet firstWallet = walletRepository.findByUserIdForUpdate(firstUserId)
                .orElseThrow(() -> new WalletNotFoundException(firstUserId));
        Wallet secondWallet = walletRepository.findByUserIdForUpdate(secondUserId)
                .orElseThrow(() -> new WalletNotFoundException(secondUserId));

        Wallet fromWallet = firstUserId.equals(fromUserId) ? firstWallet : secondWallet;
        Wallet toWallet = firstUserId.equals(fromUserId) ? secondWallet : firstWallet;

        if (fromWallet.getBalance() < amount) {
            throw new InsufficientBalanceException();
        }

        fromWallet.debit(amount);
        toWallet.credit(amount);
        walletRepository.save(fromWallet);
        walletRepository.save(toWallet);

        walletTransactionRepository.save(WalletTransaction.builder()
                .walletId(fromWallet.getId())
                .type(TransactionType.TRANSFER_OUT)
                .amount(amount)
                .balanceAfter(fromWallet.getBalance())
                .relatedWalletId(toWallet.getId())
                .description("Transfer: " + toEmail)
                .build());

        walletTransactionRepository.save(WalletTransaction.builder()
                .walletId(toWallet.getId())
                .type(TransactionType.TRANSFER_IN)
                .amount(amount)
                .balanceAfter(toWallet.getBalance())
                .relatedWalletId(fromWallet.getId())
                .description("Kelgan transfer")
                .build());

        walletEventPublisher.publishTransferCompleted(WalletTransferCompletedEvent.of(
                fromWallet.getId(), fromUserId, toWallet.getId(), toUserId, amount));

        return new TransferResult(fromWallet.getId(), toWallet.getId(), amount, fromWallet.getBalance());
    }
}
