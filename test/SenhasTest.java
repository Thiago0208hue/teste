import org.junit.Test;

import seguranca.Senhas;

public class SenhasTest extends Util {

    @Test
    public void hashTemFormatoPbkdf2ENaoGuardaASenha() {
        String hash = Senhas.hash("senha-segura-1");
        assertTrue(hash.startsWith("pbkdf2$65536$"));
        assertEquals(4, hash.split("\\$").length);
        assertFalse(hash.contains("senha-segura-1"));
    }

    @Test
    public void mesmaSenhaGeraHashesDiferentesPorCausaDoSal() {
        assertFalse(Senhas.hash("senha-segura-1").equals(Senhas.hash("senha-segura-1")));
    }

    @Test
    public void confereSoComASenhaCerta() {
        String hash = Senhas.hash("senha-segura-1");
        assertTrue(Senhas.confere("senha-segura-1", hash));
        assertFalse(Senhas.confere("senha-segura-2", hash));
    }

    @Test
    public void hashInvalidoOuNuloNaoDaErro() {
        assertFalse(Senhas.confere("x", "isto-nao-e-um-hash"));
        assertFalse(Senhas.confere("x", "pbkdf2$quebrado"));
        assertFalse(Senhas.confere("x", "pbkdf2$abc$@@$@@"));
        // hash BCrypt do projeto Spring: formato não aceito aqui, nunca dá erro
        assertFalse(Senhas.confere("x", "$2a$10$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234"));
        assertFalse(Senhas.confere("x", null));
        assertFalse(Senhas.confere(null, Senhas.hash("x")));
    }
}
