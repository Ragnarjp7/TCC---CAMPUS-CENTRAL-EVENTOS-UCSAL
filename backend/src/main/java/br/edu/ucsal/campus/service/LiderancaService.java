package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOEntidadeEstudantilResponse;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Cargo;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.repository.CargoRepository;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.repository.MembroEntidadeRepository;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.security.moderacao.Moderacoes;
import br.edu.ucsal.campus.security.moderacao.Poder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mudança de liderança: a presidência passa para outro membro ativo e quem a deixa
 * vira membro padrão. Pode fazer: a própria liderança, o coordenador do curso, Admin e CAEX.
 */
@Service
public class LiderancaService {

    private final EntidadeEstudantilRepository entidadeRepository;
    private final MembroEntidadeRepository membroRepository;
    private final CargoRepository cargoRepository;
    private final AuditoriaService auditoriaService;
    private final Moderacoes moderacoes;

    public LiderancaService(
            EntidadeEstudantilRepository entidadeRepository,
            MembroEntidadeRepository membroRepository,
            CargoRepository cargoRepository,
            AuditoriaService auditoriaService,
            Moderacoes moderacoes) {

        this.entidadeRepository = entidadeRepository;
        this.membroRepository = membroRepository;
        this.cargoRepository = cargoRepository;
        this.auditoriaService = auditoriaService;
        this.moderacoes = moderacoes;
    }

    @Transactional
    public DTOEntidadeEstudantilResponse transferir(
            Long entidadeId,
            Long novoLiderMembroId,
            UsuarioAutenticado usuario) {

        EntidadeEstudantil entidade = entidadeRepository.findById(entidadeId)
                .orElseThrow(() -> new NaoEncontradoException("Entidade estudantil não encontrada"));

        moderacoes.de(usuario).exigir(Poder.TRANSFERIR_LIDERANCA, entidade,
                "Você não pode transferir a liderança desta entidade");

        Cargo presidencia = cargoRepository
                .findByEntidadeIdAndNomeIgnoreCase(entidadeId, Cargo.NOME_PRESIDENCIA)
                .orElseThrow(() -> new ConflitoException("A entidade ainda não foi aprovada"));

        MembroEntidade novoLider = membroRepository.findById(novoLiderMembroId)
                .filter(m -> m.pertenceA(entidadeId) && m.isAtivo())
                .orElseThrow(() -> new ConflitoException("O novo líder precisa ser membro ativo da entidade"));

        if (novoLider.isPresidente()) {
            throw new ConflitoException("Este membro já lidera a entidade");
        }
        if (!novoLider.getAluno().isCursando()) {
            throw new ConflitoException("O novo líder precisa estar com o curso em andamento");
        }

        String liderAnterior = entidade.getAlunoResponsavel().getUsuario().getNome();

        membroRepository.findByAlunoIdAndEntidadeId(entidade.getAlunoResponsavel().getId(), entidadeId)
                .ifPresent(anterior -> anterior.setCargo(null));

        novoLider.setCargo(presidencia);
        entidade.setAlunoResponsavel(novoLider.getAluno());

        auditoriaService.registrar(
                usuario,
                "TRANSFERIR_LIDERANCA",
                "ENTIDADE",
                entidadeId,
                "líder=" + liderAnterior,
                "líder=" + novoLider.getAluno().getUsuario().getNome(),
                "Mudança de liderança da entidade " + entidade.getNome());

        return DTOEntidadeEstudantilResponse.de(entidade);
    }
}
