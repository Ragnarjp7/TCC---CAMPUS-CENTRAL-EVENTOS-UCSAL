package br.edu.ucsal.campus.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class FotoPerfilStorageService {

    private static final long TAMANHO_MAXIMO = 5L * 1024L * 1024L;

    private static final Set<String> TIPOS_PERMITIDOS = Set.of(
            "image/jpeg",
            "image/png"
    );

    private final Cloudinary cloudinary;

    public FotoPerfilStorageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public record FotoArmazenada(String url, String publicId) {
    }

    public FotoArmazenada armazenar(MultipartFile arquivo) {

        byte[] bytes = validar(arquivo);

        try {
            Map<?, ?> resultado = cloudinary.uploader().upload(
                    bytes,
                    ObjectUtils.asMap(
                            "folder", "campus/alunos/perfis",
                            "resource_type", "image",
                            "allowed_formats", new String[]{"jpg", "jpeg", "png"},
                            "transformation", ObjectUtils.asMap(
                                    "width", 600,
                                    "height", 600,
                                    "crop", "limit",
                                    "quality", "auto",
                                    "fetch_format", "auto"
                            )
                    )
            );

            Object url = resultado.get("secure_url");
            Object publicId = resultado.get("public_id");

            if (url == null || url.toString().isBlank()
                    || publicId == null || publicId.toString().isBlank()) {

                throw new IllegalStateException(
                        "O Cloudinary não retornou os dados necessários da imagem"
                );
            }

            return new FotoArmazenada(
                    url.toString(),
                    publicId.toString()
            );

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Não foi possível enviar a foto para o armazenamento", ex
            );
        } catch (RuntimeException ex) {
            throw new IllegalStateException(
                    "Ocorreu um erro ao armazenar a foto no Cloudinary", ex
            );
        }
    }

    public void excluir(String publicId) {

        if (publicId == null || publicId.isBlank()) {
            return;
        }

        try {
            Map<?, ?> resultado = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap("resource_type", "image")
            );

            Object status = resultado.get("result");

            if (!"ok".equals(status)) {
                throw new IllegalStateException(
                        "O Cloudinary não confirmou a exclusão da imagem"
                );
            }

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Não foi possível remover a imagem do Cloudinary", ex
            );
        }
    }

    private byte[] validar(MultipartFile arquivo) {

        if (arquivo == null || arquivo.isEmpty()) {
            throw new IllegalArgumentException(
                    "Selecione uma imagem para enviar"
            );
        }

        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException(
                    "A foto deve possuir no máximo 5 MB"
            );
        }

        String contentType = arquivo.getContentType();

        if (contentType == null
                || !TIPOS_PERMITIDOS.contains(contentType.toLowerCase(Locale.ROOT))) {

            throw new IllegalArgumentException(
                    "Formato inválido. Envie uma imagem JPG, JPEG ou PNG"
            );
        }

        String nome = arquivo.getOriginalFilename();

        if (nome == null || !(nome.toLowerCase(Locale.ROOT).endsWith(".jpg")
                || nome.toLowerCase(Locale.ROOT).endsWith(".jpeg")
                || nome.toLowerCase(Locale.ROOT).endsWith(".png"))) {

            throw new IllegalArgumentException(
                    "A extensão do arquivo deve ser JPG, JPEG ou PNG"
            );
        }

        try {
            byte[] bytes = arquivo.getBytes();

            BufferedImage imagem = ImageIO.read(
                    new ByteArrayInputStream(bytes)
            );

            if (imagem == null) {
                throw new IllegalArgumentException(
                        "O arquivo enviado não contém uma imagem válida"
                );
            }

            return bytes;

        } catch (IOException ex) {
            throw new IllegalArgumentException(
                    "Não foi possível ler a imagem enviada", ex
            );
        }
    }
}
