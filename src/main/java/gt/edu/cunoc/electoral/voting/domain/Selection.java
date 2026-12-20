package gt.edu.cunoc.electoral.voting.domain;

// Lo elegido para un cargo: una opción de la papeleta o el voto en blanco (sin opción)
public record Selection(Position position, Long optionId) {

    public static Selection of(Position position, Long optionId) {
        return new Selection(position, optionId);
    }

    public static Selection blank(Position position) {
        return new Selection(position, null);
    }

    public boolean isBlank() {
        return optionId == null;
    }
}
