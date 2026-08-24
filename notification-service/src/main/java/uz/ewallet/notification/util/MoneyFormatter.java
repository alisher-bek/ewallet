package uz.ewallet.notification.util;

/** minor units (tiyin) -> o'qilishi qulay "X XXX so'm" ko'rinishiga o'giradi. */
public final class MoneyFormatter {

    private MoneyFormatter() {
    }

    public static String toSoumDisplay(long minorUnits) {
        long soum = minorUnits / 100;
        StringBuilder sb = new StringBuilder();
        String digits = String.valueOf(soum);
        int count = 0;
        for (int i = digits.length() - 1; i >= 0; i--) {
            sb.append(digits.charAt(i));
            count++;
            if (count % 3 == 0 && i != 0) {
                sb.append(' ');
            }
        }
        return sb.reverse() + " so'm";
    }
}
