
package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.security.moderacao.Moderacoes;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.dto.DTOLoginRequest;
import br.edu.ucsal.campus.dto.DTOLoginResponse;
import br.edu.ucsal.campus.dto.DTOMeResponse;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.MembroEntidadeRepository;
import br.edu.ucsal.campus.repository.UsuarioRepository;
import br.edu.ucsal.campus.security.JwtService;
import br.edu.ucsal.campus.exception.CredenciaisInvalidasException;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final MembroEntidadeRepository membroEntidadeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TagsDeCurso tagsDeCurso;
    private final Moderacoes moderacoes;

    public AuthService(
            UsuarioRepository usuarioRepository,
            MembroEntidadeRepository membroEntidadeRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TagsDeCurso tagsDeCurso,
            Moderacoes moderacoes) {

        this.usuarioRepository = usuarioRepository;
        this.membroEntidadeRepository = membroEntidadeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tagsDeCurso = tagsDeCurso;
        this.moderacoes = moderacoes;
    }

    @Transactional(readOnly = true)
    public DTOLoginResponse login(DTOLoginRequest req) {

        if (req.email() == null || req.senha() == null) {
            throw new CredenciaisInvalidasException();
        }

        Usuario usuario = usuarioRepository
                .findByEmailIgnoreCase(req.email().trim())
                .filter(Usuario::isAtivo)
                .filter(u -> u.getSenhaHash() != null
                        && passwordEncoder.matches(
                                req.senha(),
                                u.getSenhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);

        return new DTOLoginResponse(
                jwtService.gerarToken(usuario),
                "Bearer",
                jwtService.getExpiracaoMinutos(),
                montarPerfil(usuario));
    }

    @Transactional(readOnly = true)
    public DTOMeResponse buscarUsuario(Long id) {

        Usuario usuario = usuarioRepository.buscar(id);

        return montarPerfil(usuario);
    }

    // Papéis globais + vínculos ativos em entidades (cargo e permissões) + tags de curso + poderes de moderação
    private DTOMeResponse montarPerfil(Usuario usuario) {
        return DTOMeResponse.de(
                usuario,
                membroEntidadeRepository.buscarVinculosDoUsuario(
                        usuario.getId(), StatusMembro.ATIVO),
                tagsDeCurso.doUsuario(usuario.getId()),
                moderacoes.de(UsuarioAutenticado.de(usuario)).poderes());
    }
}
