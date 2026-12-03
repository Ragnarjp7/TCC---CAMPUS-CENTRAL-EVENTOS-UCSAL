package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOAlterarSenhaRequest;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.repository.UsuarioRepository;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Troca da própria senha. Senha atual errada responde 400 (e não 401),
 * para o app não tratar o erro como sessão expirada.
 */
@Service
public class SenhaService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    public SenhaService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaService auditoriaService) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
    }

    @Transactional
    public void alterar(DTOAlterarSenhaRequest pedido, UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        Usuario conta = usuarioRepository.findById(usuario.id())
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));

        if (conta.getSenhaHash() == null || !passwordEncoder.matches(pedido.senhaAtual(), conta.getSenhaHash())) {
            throw new IllegalArgumentException("A senha atual está incorreta");
        }
        if (pedido.senhaAtual().equals(pedido.novaSenha())) {
            throw new IllegalArgumentException("A nova senha precisa ser diferente da atual");
        }
        PoliticaSenha.validar(pedido.novaSenha());

        conta.setSenhaHash(passwordEncoder.encode(pedido.novaSenha()));
        usuarioRepository.save(conta);

        // nunca registra as senhas, só o fato
        auditoriaService.registrar(usuario, "ALTERAR_SENHA", "USUARIO", conta.getId(),
                null, null, "Usuário alterou a própria senha");
    }
}
