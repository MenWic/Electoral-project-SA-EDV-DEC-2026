package gt.edu.cunoc.electoral.shared.web;

public final class RecipientMask {
    private RecipientMask() {}

    public static String mask(String address) {
        int at = address == null ? -1 : address.lastIndexOf('@');
        if (at < 1 || at == address.length() - 1) {
            return "***";
        }
        return address.substring(0, 1) + "***" + address.substring(at);
    }
}
