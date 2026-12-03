package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOCargoRequest;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Cargo;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.repository.CargoRepository;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.repository.MembroEntidadeRepository;
import br.edu.ucsal.campus.security.AutorizacaoEntidade;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * RF23 - Cargos das entidades.
 *
 * Regras contra escalada de privilégio entre alunos:
 * - só gerencia cargos quem tem GERENCIAR_CARGOS na entidade;
 * - ninguém concede uma permissão que o próprio cargo não tem (a presidência tem todas);
 * - o cargo de presidência é protegido: não é criado, editado, excluído nem atribuído por aqui;
 * - CRIAR_EVENTO é exclusivo da presidência (RF27);
 * - ninguém troca o próprio cargo nem o de quem está acima dele.
 */
@Service
public class CargoService {

    private static final int TAMANHO_MAXIMO_NOME = 80;

    private final CargoRepository cargoRepository;
    private final EntidadeEstudantilRepository entidadeEstudantilRepository;
    private final MembroEntidadeRepository membroEntidadeRepository;
    private final AutorizacaoEntidade autorizacaoEntidade;
    private final AuditoriaService auditoriaService;

    public CargoService(
            CargoRepository cargoRepository,
            EntidadeEstudantilRepository entidadeEstudantilRepository,
            MembroEntidadeRepository membroEntidadeRepository,
            AutorizacaoEntidade autorizacaoEntidade,
            AuditoriaService auditoriaService) {

        this.cargoRepository = cargoRepository;
        this.entidadeEstudantilRepository = entidadeEstudantilRepository;
        this.membroEntidadeRepository = membroEntidadeRepository;
        this.autorizacaoEntidade = autorizacaoEntidade;
        this.auditoriaService = auditoriaService;
    }

    // RF23 - Cria um novo cargo na entidade
    @Transactional
    public Cargo criar(
            Long entidadeId,
            DTOCargoRequest request,
            UsuarioAutenticado usuario) {

        MembroEntidade gestor = exigirGestorDeCargos(entidadeId, usuario);
        validarRequest(request);

        EntidadeEstudantil entidade = entidadeEstudantilRepository.findById(entidadeId)
                .orElseThrow(() -> new NaoEncontradoException("Entidade estudantil não encontrada"));

        String nome = request.nome().trim();
        Set<Permissao> permissoes = permissoesDe(request);

        validarNomeNaoReservado(nome);
        validarPermissoesConcedidas(gestor, permissoes);

        if (cargoRepository.existsByEntidadeIdAndNomeIgnoreCase(entidadeId, nome)) {
            throw new ConflitoException("Já existe um cargo com esse nome nesta entidade");
        }

        Cargo cargo = new Cargo();
        cargo.setNome(nome);
        cargo.setEntidade(entidade);
        cargo.setPermissoes(permissoes);

        Cargo cargoSalvo = cargoRepository.save(cargo);

        auditoriaService.registrar(
                usuario,
                "CRIAR_CARGO",
                "CARGO",
                cargoSalvo.getId(),
                null,
                descrever(cargoSalvo),
                "Criação do cargo na entidade " + entidade.getNome());

        return cargoSalvo;
    }

    // RF23 - Edita um cargo existente
    @Transactional
    public Cargo atualizar(
            Long entidadeId,
            Long cargoId,
            DTOCargoRequest request,
            UsuarioAutenticado usuario) {

        MembroEntidade gestor = exigirGestorDeCargos(entidadeId, usuario);
        validarRequest(request);

        Cargo cargo = buscarCargoDaEntidade(cargoId, entidadeId);
        String nome = request.nome().trim();
        Set<Permissao> novasPermissoes = permissoesDe(request);

        validarCargoGerenciavel(gestor, cargo);
        validarNomeNaoReservado(nome);
        validarPermissoesConcedidas(gestor, novasPermissoes);

        if (cargoRepository.existsByEntidadeIdAndNomeIgnoreCaseAndIdNot(entidadeId, nome, cargoId)) {
            throw new ConflitoException("Já existe outro cargo com esse nome nesta entidade");
        }

        String valoresAnteriores = descrever(cargo);

        cargo.setNome(nome);
        cargo.setPermissoes(novasPermissoes);

        Cargo cargoSalvo = cargoRepository.save(cargo);

        auditoriaService.registrar(
                usuario,
                "ATUALIZAR_CARGO",
                "CARGO",
                cargoSalvo.getId(),
                valoresAnteriores,
                descrever(cargoSalvo),
                "Atualização do cargo na entidade " + cargoSalvo.getEntidade().getNome());

        return cargoSalvo;
    }

    // RF23 - Exclui um cargo sem vínculos com membros
    @Transactional
    public void excluir(
            Long entidadeId,
            Long cargoId,
            UsuarioAutenticado usuario) {

        MembroEntidade gestor = exigirGestorDeCargos(entidadeId, usuario);

        Cargo cargo = buscarCargoDaEntidade(cargoId, entidadeId);
        validarCargoGerenciavel(gestor, cargo);

        if (membroEntidadeRepository.existsByCargoId(cargoId)) {
            throw new ConflitoException(
                    "Não é possível excluir este cargo, pois existem membros "
                            + "vinculados a ele. Remova os vínculos antes de tentar novamente");
        }

        String valoresAnteriores = descrever(cargo);
        String nomeEntidade = cargo.getEntidade().getNome();

        cargoRepository.delete(cargo);

        auditoriaService.registrar(
                usuario,
                "EXCLUIR_CARGO",
                "CARGO",
                cargoId,
                valoresAnteriores,
                null,
                "Exclusão do cargo da entidade " + nomeEntidade);
    }

    // Lista os cargos de uma entidade
    @Transactional(readOnly = true)
    public List<Cargo> listar(Long entidadeId) {

        if (!entidadeEstudantilRepository.existsById(entidadeId)) {
            throw new NaoEncontradoException("Entidade estudantil não encontrada");
        }

        return cargoRepository.findByEntidadeId(entidadeId);
    }

    // RF23 - Atribui um cargo a um membro ativo
    @Transactional
    public MembroEntidade atribuirCargo(
            Long entidadeId,
            Long membroId,
            Long cargoId,
            UsuarioAutenticado usuario) {

        MembroEntidade gestor = exigirGestorDeCargos(entidadeId, usuario);

        MembroEntidade membro = membroEntidadeRepository.findById(membroId)
                .filter(m -> m.pertenceA(entidadeId))
                .orElseThrow(() -> new NaoEncontradoException("Membro não encontrado nesta entidade"));

        if (!membro.isAtivo()) {
            throw new ConflitoException("Somente membros ativos podem receber cargos");
        }

        if (!gestor.podeGerenciar(membro)) {
            throw new AccessDeniedException(
                    "Você não pode alterar o cargo deste membro: não é permitido alterar "
                            + "o próprio cargo, o da presidência ou o de quem tem permissões que você não tem");
        }

        Cargo cargo = buscarCargoDaEntidade(cargoId, entidadeId);

        if (cargo.isPresidencia()) {
            throw new AccessDeniedException(
                    "O cargo de presidência não pode ser atribuído pelos membros da entidade");
        }

        validarPermissoesConcedidas(gestor, cargo.getPermissoes());

        String valoresAnteriores = membro.getCargo() == null
                ? "cargo=nenhum"
                : "cargoId=" + membro.getCargo().getId() + "; cargoNome=" + membro.getCargo().getNome();

        membro.setCargo(cargo);

        MembroEntidade membroSalvo = membroEntidadeRepository.save(membro);

        auditoriaService.registrar(
                usuario,
                "ATRIBUIR_CARGO",
                "MEMBRO_ENTIDADE",
                membroSalvo.getId(),
                valoresAnteriores,
                "cargoId=" + cargo.getId() + "; cargoNome=" + cargo.getNome(),
                "Alteração de cargo de membro da entidade " + membro.getEntidade().getNome());

        return membroSalvo;
    }

    // ---------- Regras ----------

    private MembroEntidade exigirGestorDeCargos(Long entidadeId, UsuarioAutenticado usuario) {
        return autorizacaoEntidade.exigirPermissao(
                usuario, entidadeId, Permissao.GERENCIAR_CARGOS, "gerenciar cargos");
    }

    private Cargo buscarCargoDaEntidade(Long cargoId, Long entidadeId) {
        return cargoRepository.findById(cargoId)
                .filter(c -> c.pertenceA(entidadeId))
                .orElseThrow(() -> new NaoEncontradoException("Cargo não encontrado nesta entidade"));
    }

    // A presidência é criada na aprovação da entidade e não pode ser duplicada
    private void validarNomeNaoReservado(String nome) {
        if (Cargo.isNomeDaPresidencia(nome)) {
            throw new ConflitoException(
                    "O nome '" + Cargo.NOME_PRESIDENCIA + "' é reservado ao cargo de presidência da entidade");
        }
    }

    // Não mexe na presidência nem em cargos com permissões que o gestor não tem
    private void validarCargoGerenciavel(MembroEntidade gestor, Cargo cargo) {
        if (cargo.isPresidencia()) {
            throw new AccessDeniedException("O cargo de presidência não pode ser alterado nem excluído");
        }

        if (!gestor.podeConceder(cargo.getPermissoes())) {
            throw new AccessDeniedException(
                    "Este cargo possui permissões que o seu cargo não tem");
        }
    }

    private void validarPermissoesConcedidas(MembroEntidade gestor, Set<Permissao> permissoes) {
        if (permissoes.contains(Permissao.CRIAR_EVENTO)) {
            throw new ConflitoException(
                    "A permissão CRIAR_EVENTO é exclusiva da presidência da entidade");
        }

        if (!gestor.podeConceder(permissoes)) {
            throw new AccessDeniedException(
                    "Você só pode conceder permissões que o seu próprio cargo possui");
        }
    }

    private void validarRequest(DTOCargoRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Os dados do cargo são obrigatórios");
        }

        if (request.nome() == null || request.nome().isBlank()) {
            throw new IllegalArgumentException("O nome do cargo é obrigatório");
        }

        if (request.nome().trim().length() > TAMANHO_MAXIMO_NOME) {
            throw new IllegalArgumentException(
                    "O nome do cargo deve ter no máximo " + TAMANHO_MAXIMO_NOME + " caracteres");
        }
    }

    private Set<Permissao> permissoesDe(DTOCargoRequest request) {
        return request.permissoes() == null || request.permissoes().isEmpty()
                ? EnumSet.noneOf(Permissao.class)
                : EnumSet.copyOf(request.permissoes());
    }

    private String descrever(Cargo cargo) {
        return "nome=" + cargo.getNome() + "; permissoes=" + cargo.getPermissoes();
    }
}
