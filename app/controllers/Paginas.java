package controllers;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.regex.Pattern;

import play.Play;
import play.mvc.Controller;
import play.mvc.Util;
import seguranca.CabecalhosDeSeguranca;

/**
 * Entrega as páginas HTML do frontend. Os arquivos ficam em html/ (fora de public/) para que só
 * possam ser acessados por aqui, sempre com os cabeçalhos de segurança. Não passam pelo motor de
 * templates do Play: o HTML é enviado exatamente como está.
 */
public class Paginas extends Controller {

    /** Só letras minúsculas: impede nomes como "../conf/application" (path traversal). */
    private static final Pattern NOME_VALIDO = Pattern.compile("[a-z]+");
    private static final Charset UTF8 = Charset.forName("UTF-8");

    public static void inicio() {
        enviar("html/index.html");
    }

    public static void pagina(String nome) {
        if (nome == null || !NOME_VALIDO.matcher(nome).matches()) {
            naoEncontrada();
        }
        enviar("html/pages/" + nome + ".html");
    }

    /** 404 em texto simples (sem a página de erro do Play, que depende do motor de templates). */
    @Util
    private static void naoEncontrada() {
        CabecalhosDeSeguranca.aplicar(response);
        response.status = 404;
        renderText("Página não encontrada.");
    }

    @Util
    private static void enviar(String caminho) {
        File arquivo = Play.getFile(caminho);
        if (arquivo == null || !arquivo.isFile()) {
            naoEncontrada();
        }
        String html;
        try {
            html = new String(Files.readAllBytes(arquivo.toPath()), UTF8);
        } catch (IOException e) {
            throw new RuntimeException("Não foi possível ler " + caminho, e);
        }
        CabecalhosDeSeguranca.aplicar(response);
        response.contentType = "text/html; charset=utf-8"; // sem isso o Play 1.5 manda só "text/html"
        renderHtml(html);
    }
}
