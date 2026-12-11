package seguranca;

import java.nio.charset.Charset;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Senhas nunca ficam guardadas "como são": só o hash PBKDF2, que é lento de propósito e usa um sal
 * aleatório por senha. O PBKDF2 já vem no Java 8, então não precisa de nenhum jar extra (mesmo padrão
 * do projeto Seguradora). Formato guardado: {@code pbkdf2$iterações$salt$hash} (salt e hash em Base64).
 */
public class Senhas {

    static final String PREFIXO = "pbkdf2$";
    static final int ITERACOES = 65536;
    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int BYTES_SALT = 16;
    private static final int BITS_HASH = 256;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    public static String hash(String senha) {
        byte[] salt = new byte[BYTES_SALT];
        ALEATORIO.nextBytes(salt);
        byte[] hash = derivar(senha, salt, ITERACOES);
        return PREFIXO + ITERACOES + "$" + Base64.getEncoder().encodeToString(salt)
                + "$" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean confere(String senha, String guardado) {
        if (senha == null || guardado == null || !guardado.startsWith(PREFIXO)) {
            return false; // inclui hashes de outro formato (ex.: BCrypt do projeto Spring)
        }
        String[] partes = guardado.split("\\$");
        if (partes.length != 4) {
            return false;
        }
        try {
            int iteracoes = Integer.parseInt(partes[1]);
            byte[] salt = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            if (iteracoes < 1) {
                return false;
            }
            return MessageDigest.isEqual(esperado, derivar(senha, salt, iteracoes));
        } catch (IllegalArgumentException e) {
            return false; // formato quebrado
        }
    }

    /**
     * Gasta o mesmo tempo de uma conferência real. Usado quando o e-mail não existe, para que o tempo
     * da resposta não revele quais e-mails têm conta.
     */
    public static void gastarTempo(String senha) {
        confere(senha, HashFalso.VALOR);
    }

    private static byte[] derivar(String senha, byte[] salt, int iteracoes) {
        try {
            PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), salt, iteracoes, BITS_HASH);
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponível neste Java", e);
        }
    }

    private static class HashFalso {
        static final String VALOR = hash("senha-que-ninguem-usa");
    }
}
