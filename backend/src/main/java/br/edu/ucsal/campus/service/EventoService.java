package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOEventoRequest;
import br.edu.ucsal.campus.dto.DTOStatusRequest;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.exception.EventoNaoEncontradoException;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Categoria;
import br.edu.ucsal.campus.model.Evento;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.CategoriaRepository;
import br.edu.ucsal.campus.repository.EventoRepository;
import br.edu.ucsal.campus.repository.InscricaoRepository;
import br.edu.ucsal.campus.repository.MembroEntidadeRepository;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.repository.UsuarioRepository;
import br.edu.ucsal.campus.security.AutorizacaoEvento;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.dto.DTOEventoAnaliseResponse;
import br.edu.ucsal.campus.dto.DTOEventoResponse;
import br.edu.ucsal.campus.dto.DTOPagina;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class EventoService {

    private final EventoRepository eventoRepository;
    private final CategoriaRepository categoriaRepository;
    private final MembroEntidadeRepository membroEntidadeRepository;
    private final EntidadeEstudantilRepository entidadeEstudantilRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoService notificacaoService;
    private final InscricaoRepository inscricaoRepository;
    private final AlunoRepository alunoRepository;
    private final AutorizacaoEvento autorizacaoEvento;
    private final AuditoriaService auditoriaService;
    private final EventoPropostaValidador propostaValidador;

    // Limite de itens por página na consulta pública
    private static final int TAMANHO_MAXIMO_PAGINA = 50;

    // Lista "IN" nunca vazia (alguns bancos não aceitam IN ())
    private static final List<Long> NENHUMA_ENTIDADE = List.of(-1L);

    public EventoService(
            EventoRepository eventoRepository,
            CategoriaRepository categoriaRepository,
            MembroEntidadeRepository membroEntidadeRepository,
            EntidadeEstudantilRepository entidadeEstudantilRepository,
            NotificacaoService notificacaoService,
            InscricaoRepository inscricaoRepository,
            AlunoRepository alunoRepository,
            UsuarioRepository usuarioRepository,
            AutorizacaoEvento autorizacaoEvento,
            AuditoriaService auditoriaService,
            EventoPropostaValidador propostaValidador) {

        this.eventoRepository = eventoRepository;
        this.categoriaRepository = categoriaRepository;
        this.membroEntidadeRepository = membroEntidadeRepository;
        this.entidadeEstudantilRepository = entidadeEstudantilRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacaoService = notificacaoService;
        this.inscricaoRepository = inscricaoRepository;
        this.alunoRepository = alunoRepository;
        this.autorizacaoEvento = autorizacaoEvento;
        this.auditoriaService = auditoriaService;
        this.propostaValidador = propostaValidador;
    }

    // Lista todos os eventos
    @Transactional(readOnly = true)
    public List<DTOEventoResponse> listarTodos() {
        return paraResposta(eventoRepository.findAllComCategoria(), null);
    }

    // Busca evento por ID respeitando as regras de acesso
    @Transactional(readOnly = true)
    public DTOEventoResponse buscarPorId(Long id, UsuarioAutenticado usuario) {

        Evento evento = eventoRepository.findDetalhadoById(id)
                .orElseThrow(() ->
                        new EventoNaoEncontradoException(
                                "Evento não encontrado"));

        validarAcesso(evento, usuario);

        return paraResposta(List.of(evento), usuario).get(0);
    }

    // Evento não aprovado é "inexistente" para visitantes e proibido para quem não tem relação com ele
    private void validarAcesso(Evento evento, UsuarioAutenticado usuario) {
        if (autorizacaoEvento.podeVisualizar(evento, usuario)) {
            return;
        }
        if (usuario == null) {
            throw new EventoNaoEncontradoException("Evento não encontrado");
        }
        throw new AccessDeniedException("Você não tem permissão para visualizar este evento");
    }

    // RF31/RF33 - Eventos aprovados e ainda não encerrados, com filtros opcionais.
    // Aberto a visitantes; para aluno logado, informa também se ele já está inscrito.
    @Transactional(readOnly = true)
    public DTOPagina<DTOEventoResponse> buscarDisponiveis(
            String busca,
            Long categoriaId,
            String modalidade,
            LocalDate inicio,
            LocalDate fim,
            int pagina,
            int tamanho,
            UsuarioAutenticado usuario) {

        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new IllegalArgumentException(
                    "A data final deve ser posterior ou igual à data inicial");
        }

        // "Disponível" = ainda não terminou; um início no passado não traz eventos encerrados
        LocalDate de = inicio == null || inicio.isBefore(LocalDate.now())
                ? LocalDate.now()
                : inicio;
        LocalDate ate = fim == null ? LocalDate.of(9999, 12, 31) : fim;

        PageRequest pageable = PageRequest.of(
                Math.max(0, pagina),
                Math.min(Math.max(1, tamanho), TAMANHO_MAXIMO_PAGINA),
                Sort.by("dataInicio").ascending().and(Sort.by("id")));

        Page<Evento> resultado = eventoRepository.buscarComFiltros(
                Evento.StatusEvento.APROVADO,
                de,
                ate,
                categoriaId,
                normalizar(modalidade),
                isVazio(busca) ? "" : "%" + normalizar(busca) + "%",
                pageable);

        return DTOPagina.de(resultado, paraResposta(resultado.getContent(), usuario));
    }

    // Lista eventos por status
    @Transactional(readOnly = true)
    public List<DTOEventoResponse> listarPorStatus(Evento.StatusEvento status) {
        return paraResposta(eventoRepository.findByStatusComCategoria(status), null);
    }

    // Lista eventos aprovados de uma categoria
    @Transactional(readOnly = true)
    public List<DTOEventoResponse> listarPorCategoria(Long categoriaId) {

        return paraResposta(eventoRepository.findByCategoriaIdAndStatus(
                categoriaId,
                Evento.StatusEvento.APROVADO
        ), null);
    }

    // Converte para o DTO buscando os inscritos (e a inscrição do aluno) em lote
    private List<DTOEventoResponse> paraResposta(
            List<Evento> eventos,
            UsuarioAutenticado usuario) {

        if (eventos.isEmpty()) {
            return List.of();
        }

        List<Long> ids = eventos.stream().map(Evento::getId).toList();

        Map<Long, Long> inscritos = new HashMap<>();
        for (Object[] linha : inscricaoRepository.contarPorEventos(ids)) {
            inscritos.put((Long) linha[0], ((Number) linha[1]).longValue());
        }

        // null = não se aplica (visitante ou usuário que não é aluno)
        Set<Long> inscricoesDoAluno = Optional.ofNullable(usuario)
                .filter(UsuarioAutenticado::isAluno)
                .flatMap(u -> alunoRepository.findByUsuarioId(u.id()))
                .map(aluno -> Set.copyOf(inscricaoRepository.findEventoIdsInscritos(aluno.getId(), ids)))
                .orElse(null);

        return eventos.stream()
                .map(e -> DTOEventoResponse.de(
                        e,
                        inscritos.getOrDefault(e.getId(), 0L),
                        inscricoesDoAluno == null
                                ? null
                                : inscricoesDoAluno.contains(e.getId())))
                .toList();
    }

    private String normalizar(String s) {
        return isVazio(s) ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    // RF27 - Cadastra evento acadêmico ou extracurricular.
    // - Pela entidade (entidadeId informado): presidência (CRIAR_EVENTO), professor orientador,
    //   CAEX ou ADMIN.
    // - Sem entidade: professores, coordenadores, CAEX e ADMIN.
    // Eventos de CAEX/ADMIN já nascem aprovados; os demais vão para a fila do CAEX (RF29).
    @Transactional
    public DTOEventoAnaliseResponse criar(
            DTOEventoRequest request,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Os dados do evento são obrigatórios");
        }

        Usuario autor = usuarioRepository.findById(usuario.id())
                .orElseThrow(() -> new AccessDeniedException("Usuário não encontrado"));

        EntidadeEstudantil entidade = null;

        if (request.entidadeId() != null) {
            entidade = entidadeEstudantilRepository.findById(request.entidadeId())
                    .orElseThrow(() -> new NaoEncontradoException("Entidade estudantil não encontrada"));

            if (!entidade.isAprovada()) {
                throw new ConflitoException(
                        "Somente entidades aprovadas podem cadastrar eventos");
            }

            if (!autorizacaoEvento.podeCriarPelaEntidade(entidade, usuario)) {
                throw new AccessDeniedException(
                        "Somente a presidência da entidade, o professor orientador, "
                                + "o CAEX ou o ADMIN podem cadastrar eventos por ela");
            }

        } else if (!autorizacaoEvento.podeCriarSemEntidade(usuario)) {
            throw new IllegalArgumentException(
                    "Informe a entidade responsável pelo evento. "
                            + "Sem entidade, somente professores, coordenadores, CAEX e ADMIN podem cadastrar eventos");
        }

        Evento evento = new Evento();
        preencher(evento, request);
        evento.setEntidade(entidade);
        evento.setCriadoPor(autor);

        // Eventos cadastrados por quem os analisa (CAEX/ADMIN) já nascem aprovados.
        boolean criadoPeloCaex = autorizacaoEvento.analisaEventos(usuario);

        if (criadoPeloCaex) {
            evento.setStatus(Evento.StatusEvento.APROVADO);
            evento.setObservacaoCaex("Evento cadastrado diretamente pelo CAEX.");
        } else {
            evento.setStatus(Evento.StatusEvento.AGUARDANDO_ANALISE);
        }

        Evento salvo = eventoRepository.save(evento);

        if (!criadoPeloCaex) {
            notificacaoService.notificarCaex(
                    salvo,
                    "Novo evento aguardando análise: '" + salvo.getTitulo() + "'"
                            + descreverResponsavel(salvo) + ".");
        }

        return DTOEventoAnaliseResponse.de(salvo);
    }

    // Copia e valida os dados do formulário (cadastro e reenvio)
    private void preencher(Evento evento, DTOEventoRequest request) {

        if (request.categoriaId() == null) {
            throw new IllegalArgumentException("A categoria é obrigatória");
        }

        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Categoria não encontrada"));

        Evento dadosRecebidos = request.toEvento();
        copiarDados(evento, dadosRecebidos);

        evento.setDescricao(aparar(request.descricao()));
        evento.setLocal(aparar(request.local()));
        evento.setModalidade(aparar(request.modalidade()));
        evento.setCapacidade(request.capacidade());
        evento.setCategoria(categoria);
        evento.setProposta(isVazio(request.proposta()) ? null : request.proposta());

        propostaValidador.validar(evento);

        // Evento gratuito não guarda valor
        if (evento.getTipoInvestimento() != Evento.TipoInvestimento.PAGO) {
            evento.setValor(null);
        }
    }

    // " (responsável: Fulano, Entidade X)" para as mensagens ao CAEX
    private String descreverResponsavel(Evento evento) {
        String nome = evento.getCriadoPor() != null ? evento.getCriadoPor().getNome() : null;
        String entidade = evento.getEntidade() != null ? evento.getEntidade().getNome() : null;

        if (nome == null && entidade == null) {
            return "";
        }
        if (nome == null) {
            return " (" + entidade + ")";
        }
        return " (responsável: " + nome + (entidade != null ? ", " + entidade : "") + ")";
    }

    private String aparar(String s) {
        return s == null ? null : s.trim();
    }

    // RF27 - Eventos pelos quais o usuário responde, com a situação na análise do CAEX
    @Transactional(readOnly = true)
    public List<DTOEventoAnaliseResponse> listarDoResponsavel(UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        Set<Long> entidadeIds = new HashSet<>(entidadeEstudantilRepository.buscarIdsOrientadasPor(usuario.id()));

        for (MembroEntidade m : membroEntidadeRepository.buscarVinculosDoUsuario(usuario.id(), StatusMembro.ATIVO)) {
            if (m.possui(Permissao.CRIAR_EVENTO) || m.possui(Permissao.EDITAR_EVENTO)) {
                entidadeIds.add(m.getEntidade().getId());
            }
        }

        return eventoRepository.buscarDoResponsavel(
                        usuario.id(),
                        entidadeIds.isEmpty() ? NENHUMA_ENTIDADE : List.copyOf(entidadeIds))
                .stream()
                .map(DTOEventoAnaliseResponse::de)
                .toList();
    }

    // RF29 - Fila de análise do CAEX (padrão: aguardando análise)
    @Transactional(readOnly = true)
    public List<DTOEventoAnaliseResponse> listarParaAnalise(Evento.StatusEvento status) {
        return eventoRepository.buscarParaAnalise(
                        status == null ? Evento.StatusEvento.AGUARDANDO_ANALISE : status)
                .stream()
                .map(DTOEventoAnaliseResponse::de)
                .toList();
    }

    // RF29 - Detalhe para análise: CAEX/ADMIN ou quem responde pelo evento
    @Transactional(readOnly = true)
    public DTOEventoAnaliseResponse buscarParaAnalise(Long id, UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        Evento evento = eventoRepository.findParaAnaliseById(id)
                .orElseThrow(() ->
                        new EventoNaoEncontradoException(
                                "Evento não encontrado"));

        if (!autorizacaoEvento.podeVerProposta(evento, usuario)) {
            throw new AccessDeniedException(
                    "Você não tem permissão para visualizar a proposta deste evento");
        }

        return DTOEventoAnaliseResponse.de(evento);
    }

    // Reenvia o evento ao CAEX depois de uma solicitação de ajustes.
    // Pode reenviar: quem criou, o orientador ou membro da entidade com EDITAR_EVENTO.
    // A entidade do evento não muda.
    @Transactional
    public DTOEventoAnaliseResponse atualizarEvento(
            Long id,
            DTOEventoRequest request,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Os dados do evento são obrigatórios");
        }

        Evento evento = eventoRepository.findParaAnaliseById(id)
                .orElseThrow(() ->
                        new EventoNaoEncontradoException("Evento não encontrado"));

        if (!autorizacaoEvento.podeEditar(evento, usuario)) {
            throw new AccessDeniedException(
                    "Você não tem permissão para editar este evento");
        }

        if (evento.getStatus() != Evento.StatusEvento.AJUSTES_SOLICITADOS) {
            throw new ConflitoException(
                    "Somente eventos com ajustes solicitados pelo CAEX podem ser editados");
        }

        preencher(evento, request);

        // Volta para a fila do CAEX. A observação anterior é preservada
        // para que o CAEX confira se os ajustes pedidos foram feitos.
        evento.setStatus(Evento.StatusEvento.AGUARDANDO_ANALISE);
        evento.setEnviadoEm(LocalDateTime.now());

        Evento salvo = eventoRepository.save(evento);

        notificacaoService.notificarCaex(
                salvo,
                "O evento '" + salvo.getTitulo() + "' foi reenviado com os ajustes solicitados"
                        + descreverResponsavel(salvo) + ".");

        return DTOEventoAnaliseResponse.de(salvo);
    }

    private static final Map<Evento.StatusEvento, Set<Evento.StatusEvento>> TRANSICOES =
            Map.of(
                    Evento.StatusEvento.AGUARDANDO_ANALISE,
                    EnumSet.of(
                            Evento.StatusEvento.APROVADO,
                            Evento.StatusEvento.AJUSTES_SOLICITADOS,
                            Evento.StatusEvento.REJEITADO
                    ),

                    Evento.StatusEvento.AJUSTES_SOLICITADOS,
                    EnumSet.of(
                            Evento.StatusEvento.AGUARDANDO_ANALISE,
                            Evento.StatusEvento.REJEITADO,
                            Evento.StatusEvento.CANCELADO
                    ),

                    Evento.StatusEvento.APROVADO,
                    EnumSet.of(
                            Evento.StatusEvento.CANCELADO,
                            Evento.StatusEvento.ENCERRADO
                    ),

                    Evento.StatusEvento.REJEITADO,
                    EnumSet.noneOf(Evento.StatusEvento.class),

                    Evento.StatusEvento.CANCELADO,
                    EnumSet.noneOf(Evento.StatusEvento.class),

                    Evento.StatusEvento.ENCERRADO,
                    EnumSet.noneOf(Evento.StatusEvento.class)
            );

    // Atualiza status do evento: somente CAEX e ADMIN
    @Transactional
    public Evento atualizarStatus(
            Long id,
            DTOStatusRequest request,
            UsuarioAutenticado usuario) {

        autorizacaoEvento.exigirAnalise(usuario);

        if (request == null || request.status() == null) {
            throw new IllegalArgumentException(
                    "O status é obrigatório");
        }

        Evento evento = eventoRepository.findById(id)
                .orElseThrow(() ->
                        new EventoNaoEncontradoException(
                                "Evento não encontrado"));

        Evento.StatusEvento novoStatus = request.status();
        Evento.StatusEvento statusAtual = evento.getStatus();

        if (!TRANSICOES.getOrDefault(statusAtual, Set.of())
                .contains(novoStatus)) {

            throw new ConflitoException(
                    "Não é possível mudar o status de "
                            + statusAtual + " para " + novoStatus);
        }

        boolean decisaoCaex =
                novoStatus == Evento.StatusEvento.APROVADO
                || novoStatus == Evento.StatusEvento.AJUSTES_SOLICITADOS
                || novoStatus == Evento.StatusEvento.REJEITADO;

        String observacao = request.observacao();

        boolean semObservacao = observacao == null || observacao.isBlank();

        // Na aprovação a observação é opcional; ajustes e rejeição exigem justificativa
        if (decisaoCaex
                && novoStatus != Evento.StatusEvento.APROVADO
                && semObservacao) {

            throw new IllegalArgumentException(
                    "A observação é obrigatória para solicitar ajustes ou rejeitar o evento");
        }

        if (decisaoCaex && !semObservacao && observacao.length() > 1000) {
            throw new IllegalArgumentException(
                    "A observação deve ter no máximo 1000 caracteres");
        }

        if (novoStatus == Evento.StatusEvento.APROVADO
                && eventoJaTerminou(evento)) {

            throw new IllegalArgumentException(
                    "Não é possível aprovar um evento que já terminou");
        }

        String valoresAnteriores =
                "status=" + statusAtual
                + "; observacao=" + evento.getObservacaoCaex();

        if (decisaoCaex) {
            evento.setObservacaoCaex(semObservacao ? null : observacao.trim());
        }

        evento.setStatus(novoStatus);

        Evento eventoAtualizado = eventoRepository.save(evento);

        auditoriaService.registrar(
                usuario,
                "ATUALIZAR_STATUS_EVENTO",
                "EVENTO",
                eventoAtualizado.getId(),
                valoresAnteriores,
                "status=" + novoStatus + "; observacao=" + eventoAtualizado.getObservacaoCaex(),
                "Mudança de status do evento " + eventoAtualizado.getTitulo());

        // Avisa quem responde pelo evento (membros ativos da entidade e quem o criou)
        if (decisaoCaex) {

            String mensagem = switch (novoStatus) {
                case APROVADO ->
                        "O evento '" + eventoAtualizado.getTitulo()
                                + "' foi aprovado pelo CAEX.";

                case AJUSTES_SOLICITADOS ->
                        "O CAEX solicitou ajustes no evento '"
                                + eventoAtualizado.getTitulo()
                                + "'. Justificativa: "
                                + eventoAtualizado.getObservacaoCaex();

                case REJEITADO ->
                        "O evento '" + eventoAtualizado.getTitulo()
                                + "' foi rejeitado pelo CAEX."
                                + " Justificativa: "
                                + eventoAtualizado.getObservacaoCaex();

                default -> "";
            };

            notificacaoService.notificarResponsaveis(eventoAtualizado, mensagem);
        }

        return eventoAtualizado;
    }

    // Verifica se o evento já terminou (data fim + hora fim)
    private boolean eventoJaTerminou(Evento evento) {

        if (evento.getDataFim() == null) {
            return true;
        }

        LocalDateTime fim = evento.getHoraFim() != null
                ? evento.getDataFim().atTime(evento.getHoraFim())
                : evento.getDataFim().plusDays(1).atStartOfDay();

        return fim.isBefore(LocalDateTime.now());
    }

    // Copia os campos editáveis do formulário para o evento existente
    private void copiarDados(Evento destino, Evento origem) {

        destino.setProponenteNome(origem.getProponenteNome());
        destino.setProponenteCpf(origem.getProponenteCpf());
        destino.setProponenteEmail(origem.getProponenteEmail());
        destino.setProponenteTelefone(origem.getProponenteTelefone());
        destino.setProponenteLattes(origem.getProponenteLattes());
        destino.setProponenteMiniCurriculo(origem.getProponenteMiniCurriculo());

        destino.setTitulo(origem.getTitulo());
        destino.setDescricao(origem.getDescricao());
        destino.setLocal(origem.getLocal());
        destino.setModalidade(origem.getModalidade());
        destino.setCapacidade(origem.getCapacidade());
        destino.setCategoria(origem.getCategoria());
        destino.setCaracterizacaoAtividade(origem.getCaracterizacaoAtividade());
        destino.setAreaTematica(origem.getAreaTematica());
        destino.setAbrangencia(origem.getAbrangencia());
        destino.setTipoExtensao(origem.getTipoExtensao());
        destino.setApresentacao(origem.getApresentacao());
        destino.setPublicarNoCampus(origem.isPublicarNoCampus());
        destino.setObjetivoGeral(origem.getObjetivoGeral());
        destino.setObjetivosEspecificos(origem.getObjetivosEspecificos());
        destino.setPublicoAlvo(origem.getPublicoAlvo());
        destino.setTipoLocal(origem.getTipoLocal());
        destino.setLocalDetalhe(origem.getLocalDetalhe());
        destino.setEspacoRealizacao(origem.getEspacoRealizacao());
        destino.setEspecificacaoEspaco(origem.getEspecificacaoEspaco());
        destino.setFaixaVagas(origem.getFaixaVagas());

        destino.getRecursos().clear();
        if (origem.getRecursos() != null) {
            destino.getRecursos().addAll(origem.getRecursos());
        }
        destino.setRecursosOutro(origem.getRecursosOutro());

        destino.setDataInicio(origem.getDataInicio());
        destino.setDataFim(origem.getDataFim());
        destino.setHoraInicio(origem.getHoraInicio());
        destino.setHoraFim(origem.getHoraFim());
        destino.setDiasHorarios(origem.getDiasHorarios());
        destino.setProgramacao(origem.getProgramacao());

        destino.setEmiteCertificado(origem.isEmiteCertificado());

        destino.setTipoInvestimento(origem.getTipoInvestimento());
        destino.setValor(origem.getValor());

        destino.setLinkPecasPublicitarias(origem.getLinkPecasPublicitarias());
        destino.setObservacoes(origem.getObservacoes());
        destino.setAutorizacaoLgpd(origem.isAutorizacaoLgpd());
    }

    private boolean isVazio(String valor) {
        return valor == null || valor.isBlank();
    }

    // Eventos aprovados que acontecem em um dia
    @Transactional(readOnly = true)
    public List<DTOEventoResponse> listarPorData(LocalDate data) {

        if (data == null) {
            throw new IllegalArgumentException(
                    "A data é obrigatória");
        }

        return paraResposta(eventoRepository.findByPeriodoAndStatus(
                data,
                data,
                Evento.StatusEvento.APROVADO
        ), null);
    }

    // Eventos aprovados dentro de um período
    @Transactional(readOnly = true)
    public List<DTOEventoResponse> listarPorPeriodo(LocalDate inicio, LocalDate fim) {

        if (inicio == null || fim == null) {
            throw new IllegalArgumentException(
                    "As datas inicial e final são obrigatórias");
        }

        if (fim.isBefore(inicio)) {
            throw new IllegalArgumentException(
                    "A data final deve ser posterior ou igual à data inicial");
        }

        return paraResposta(eventoRepository.findByPeriodoAndStatus(
                inicio,
                fim,
                Evento.StatusEvento.APROVADO
        ), null);
    }
}
