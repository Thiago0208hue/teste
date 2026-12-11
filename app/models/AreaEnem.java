package models;

import java.util.Optional;

public enum AreaEnem {
    MATEMATICA("Matemática"),
    NATUREZA("Ciências da Natureza"),
    REDACAO("Redação"),
    LINGUAGENS("Linguagens"),
    HUMANAS("Ciências Humanas");

    private final String rotulo;

    AreaEnem(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    /** Aceita a chave em minúsculas ou maiúsculas (matematica, MATEMATICA). */
    public static Optional<AreaEnem> daChave(String chave) {
        if (chave == null || chave.trim().isEmpty()) return Optional.empty();
        try {
            return Optional.of(valueOf(chave.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Área do ENEM a que uma disciplina pertence (as mesmas do formulário de onboarding). */
    public static Optional<AreaEnem> daDisciplina(String disciplina) {
        if (disciplina == null) return Optional.empty();
        switch (disciplina) {
            case "Matemática":
                return Optional.of(MATEMATICA);
            case "Física":
            case "Química":
            case "Biologia":
                return Optional.of(NATUREZA);
            case "Português":
            case "Literatura":
            case "Inglês/Espanhol":
                return Optional.of(LINGUAGENS);
            case "Redação":
                return Optional.of(REDACAO);
            case "História":
            case "Geografia":
            case "Filosofia":
            case "Sociologia":
                return Optional.of(HUMANAS);
            default:
                return Optional.empty();
        }
    }
}
