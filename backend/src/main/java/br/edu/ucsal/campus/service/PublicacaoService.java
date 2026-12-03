package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOPublicacaoFiltro;
import br.edu.ucsal.campus.dto.DTOPublicacaoRequest;
import br.edu.ucsal.campus.dto.DTOPublicacaoResponse;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Aluno;
import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.Publicacao;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.PublicoPublicacao;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.model.enums.TipoAutorPublicacao;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.CursoRepository;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.repository.ProfessorRepository;
import br.edu.ucsal.campus.repository.PublicacaoRepository;
import br.edu.ucsal.campus.repository.UsuarioRepository;
import br.edu.ucsal.campus.security.AutorizacaoEntidade;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.security.moderacao.Moderacoes;
import br.edu.ucsal.campus.security.moderacao.PerfilModeracao;
import br.edu.ucsal.campus.security.moderacao.Poder;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Publicações (RF11 a RF17).
 *
 * Quem modera cada publicação vem da hierarquia de moderação ({@link Poder#MODERAR_PUBLICACOES}):
 * Admin e CAEX alcançam todas; a coordenação, as específicas dos cursos que coordena.
 * Em nome de quem o usuário publica vem de {@link TipoAutorPublicacao#de}.
 */
@Service
public class PublicacaoService {

    private static final Poder MODERAR = Poder.MODERAR_PUBLICACOES;

    private final PublicacaoRepository publicacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProfessorRepository professorRepository;
    private final AlunoRepository alunoRepository;
    private final CursoRepository cursoRepository;
    private final EntidadeEstudantilRepository entidadeEstudantilRepository;
    private final AutorizacaoEntidade autorizacaoEntidade;
    private final Moderacoes moderacoes;
    private final AuditoriaService auditoriaService;

    public PublicacaoService(
            PublicacaoRepository publicacaoRepository,
            UsuarioRepository usuarioRepository,
            ProfessorRepository professorRepository,
            AlunoRepository alunoRepository,
            CursoRepository cursoRepository,
            EntidadeEstudantilRepository entidadeEstudantilRepository,
            AutorizacaoEntidade autorizacaoEntidade,
            Moderacoes moderacoes,
            AuditoriaService auditoriaService) {

        this.publicacaoRepository = publicacaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.professorRepository = professorRepository;
        this.alunoRepository = alunoRepository;
        this.cursoRepository = cursoRepository;
        this.entidadeEstudantilRepository = entidadeEstudantilRepository;
        this.autorizacaoEntidade = autorizacaoEntidade;
        this.moderacoes = moderacoes;
        this.auditoriaService = auditoriaService;
    }

    // RF12, RF13 e RF14 - Criar publicação
    @Transactional
    public DTOPublicacaoResponse criar(
            DTOPublicacaoRequest request,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);
        validarConteudo(request);

        Usuario autor = buscarUsuario(usuario.id());
        TipoAutorPublicacao tipoAutor = identificarTipoAutor(usuario);

        Publicacao publicacao = new Publicacao();
        publicacao.setAutor(autor);
        publicacao.setTipoAutor(tipoAutor);

        if (publicacao.isDaEntidade()) {
            publicacao.setEntidadeAutora(validarPublicacaoEntidade(request.entidadeId(), usuario));
        } else if (request.entidadeId() != null) {
            throw new IllegalArgumentException(
                    "Somente publicações de entidades podem informar uma entidade autora");
        }

        aplicarPublico(publicacao, request);
        validarAlcance(publicacao, usuario, moderacoes.de(usuario));

        publicacao.setTitulo(request.titulo().trim());
        publicacao.setConteudo(request.conteudo().trim());
        publicacao.setDataCriacao(LocalDateTime.now());
        publicacao.setAtiva(true);

        Publicacao salva = publicacaoRepository.save(publicacao);

        auditoriaService.registrar(
                usuario,
                "CRIAR_PUBLICACAO",
                "PUBLICACAO",
                salva.getId(),
                null,
                "titulo=" + salva.getTitulo()
                        + "; tipoAutor=" + tipoAutor
                        + "; publico=" + salva.getPublico(),
                "Publicação criada");

        return DTOPublicacaoResponse.de(salva);
    }

    // RF15 - Editar publicação: o autor ou quem a modera
    @Transactional
    public DTOPublicacaoResponse atualizar(
            Long id,
            DTOPublicacaoRequest request,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);
        validarConteudo(request);

        Publicacao publicacao = buscarPublicacao(id);
        PerfilModeracao perfil = moderacoes.de(usuario);

        if (!publicacao.isDoAutor(usuario.id()) && !modera(perfil, publicacao)) {
            throw new AccessDeniedException(
                    "Você não tem permissão para editar esta publicação");
        }

        validarVinculoDaEntidade(publicacao, request, usuario, perfil);

        String tituloAnterior = publicacao.getTitulo();
        String conteudoAnterior = publicacao.getConteudo();

        publicacao.setTitulo(request.titulo().trim());
        publicacao.setConteudo(request.conteudo().trim());

        aplicarPublico(publicacao, request);
        validarAlcance(publicacao, usuario, perfil);

        publicacao.setDataAtualizacao(LocalDateTime.now());

        Publicacao salva = publicacaoRepository.save(publicacao);

        auditoriaService.registrar(
                usuario,
                "EDITAR_PUBLICACAO",
                "PUBLICACAO",
                salva.getId(),
                "titulo=" + tituloAnterior
                        + "; conteudo=" + conteudoAnterior,
                "titulo=" + salva.getTitulo()
                        + "; conteudo=" + salva.getConteudo(),
                "Publicação atualizada");

        return DTOPublicacaoResponse.de(salva);
    }

    // RF16 - Exclusão lógica de publicação
    @Transactional
    public void excluir(Long id, UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        Publicacao publicacao = buscarPublicacao(id);

        if (!podeExcluir(publicacao, usuario)) {
            throw new AccessDeniedException(
                    "Você não tem permissão para excluir esta publicação");
        }

        publicacao.setAtiva(false);
        publicacao.setDataExclusao(LocalDateTime.now());

        publicacaoRepository.save(publicacao);

        auditoriaService.registrar(
                usuario,
                "EXCLUIR_PUBLICACAO",
                "PUBLICACAO",
                publicacao.getId(),
                "ativa=true",
                "ativa=false",
                "Publicação removida da visualização do sistema");
    }

    // RF11 e RF17 - Feed institucional do aluno
    @Transactional(readOnly = true)
    public Page<DTOPublicacaoResponse> listarFeed(
            UsuarioAutenticado usuario,
            Pageable pageable) {

        UsuarioAutenticado.exigir(usuario);

        Aluno aluno = alunoRepository.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new AccessDeniedException(
                        "O feed institucional é destinado aos alunos"));

        return publicacaoRepository.buscarFeedPorCurso(
                aluno.getCurso().getId(),
                TipoAutorPublicacao.COORDENADOR,
                PublicoPublicacao.GERAL,
                PublicoPublicacao.CURSO_ESPECIFICO,
                pageable)
                .map(DTOPublicacaoResponse::de);
    }

    // Publicações criadas pelo usuário ou pelas entidades das quais participa
    @Transactional(readOnly = true)
    public Page<DTOPublicacaoResponse> listarMinhas(
            UsuarioAutenticado usuario,
            Pageable pageable) {

        UsuarioAutenticado.exigir(usuario);

        return publicacaoRepository.buscarMinhasPublicacoes(
                usuario.id(),
                StatusMembro.ATIVO,
                pageable)
                .map(DTOPublicacaoResponse::de);
    }

    // Consulta uma publicação ativa respeitando seu público
    @Transactional(readOnly = true)
    public DTOPublicacaoResponse buscarPorId(
            Long id,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        Publicacao publicacao = buscarPublicacao(id);

        if (!podeVisualizar(publicacao, usuario)) {
            throw new AccessDeniedException(
                    "Você não tem permissão para visualizar esta publicação");
        }

        return DTOPublicacaoResponse.de(publicacao);
    }

    // Consulta administrativa com filtros.
    // Quem modera a instituição vê tudo; a coordenação, as gerais e as dos cursos que coordena.
    @Transactional(readOnly = true)
    public Page<DTOPublicacaoResponse> pesquisarAdministrativamente(
            DTOPublicacaoFiltro filtro,
            UsuarioAutenticado usuario,
            Pageable pageable) {

        PerfilModeracao perfil = moderacoes.de(usuario);
        DTOPublicacaoFiltro f = filtro != null
                ? filtro
                : new DTOPublicacaoFiltro(null, null, null, null, null);
        String texto = normalizarTexto(f.texto());

        Page<Publicacao> resultado = perfil.consultar(
                MODERAR,
                () -> publicacaoRepository.pesquisarAdministrativamente(
                        texto, f.tipoAutor(), f.publico(), f.cursoId(), f.autorId(), pageable),
                cursos -> publicacaoRepository.pesquisarPorCurso(
                        texto,
                        f.tipoAutor(),
                        f.publico(),
                        restringirAoFiltro(cursos, f.cursoId()),
                        PublicoPublicacao.GERAL,
                        TipoAutorPublicacao.COORDENADOR,
                        f.autorId(),
                        pageable),
                () -> {
                    throw new AccessDeniedException(
                            "Somente CAEX, ADMIN ou coordenadores podem consultar publicações administrativamente");
                });

        return resultado.map(DTOPublicacaoResponse::de);
    }

    // Cursos que o usuário modera, reduzidos ao curso do filtro quando ele é informado
    private Set<Long> restringirAoFiltro(Set<Long> cursos, Long cursoFiltrado) {
        if (cursoFiltrado == null) {
            return cursos;
        }
        if (!cursos.contains(cursoFiltrado)) {
            throw new AccessDeniedException(
                    "Você só pode consultar publicações dos cursos que coordena");
        }
        return Set.of(cursoFiltrado);
    }

    // Em nome de quem publica: a prioridade está em TipoAutorPublicacao; a docência exige cadastro de professor
    private TipoAutorPublicacao identificarTipoAutor(UsuarioAutenticado usuario) {

        TipoAutorPublicacao tipo = TipoAutorPublicacao.de(usuario.papeis())
                .orElseThrow(() -> new AccessDeniedException(
                        "Seu perfil não pode criar publicações"));

        if (tipo.isDocente() && !professorRepository.existsByUsuarioId(usuario.id())) {
            throw new AccessDeniedException(
                    "Publicar como " + tipo.name().toLowerCase() + " exige cadastro de professor vinculado");
        }

        return tipo;
    }

    private EntidadeEstudantil validarPublicacaoEntidade(
            Long entidadeId,
            UsuarioAutenticado usuario) {

        if (entidadeId == null) {
            throw new IllegalArgumentException(
                    "Informe a entidade responsável pela publicação");
        }

        EntidadeEstudantil entidade = entidadeEstudantilRepository.findById(entidadeId)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Entidade estudantil não encontrada"));

        if (!entidade.isAprovada()) {
            throw new ConflitoException(
                    "Somente entidades aprovadas podem publicar conteúdo");
        }

        autorizacaoEntidade.exigirPermissao(
                usuario, entidadeId, Permissao.PUBLICAR, "publicar pela entidade");

        return entidade;
    }

    // A entidade autora não muda. Quem modera edita sem ser membro;
    // o autor precisa continuar podendo publicar pela entidade.
    private void validarVinculoDaEntidade(
            Publicacao publicacao,
            DTOPublicacaoRequest request,
            UsuarioAutenticado usuario,
            PerfilModeracao perfil) {

        if (!publicacao.isDaEntidade()) {
            if (request.entidadeId() != null) {
                throw new IllegalArgumentException(
                        "Esta publicação não pertence a uma entidade");
            }
            return;
        }

        if (publicacao.getEntidadeAutora() == null
                || !publicacao.getEntidadeAutora().getId().equals(request.entidadeId())) {
            throw new IllegalArgumentException(
                    "A entidade autora da publicação não pode ser alterada");
        }

        if (!modera(perfil, publicacao)) {
            validarPublicacaoEntidade(request.entidadeId(), usuario);
        }
    }

    private void aplicarPublico(
            Publicacao publicacao,
            DTOPublicacaoRequest request) {

        if (request.publico() == null) {
            throw new IllegalArgumentException(
                    "O público da publicação é obrigatório");
        }

        publicacao.setPublico(request.publico());

        if (request.publico() == PublicoPublicacao.GERAL) {
            if (request.cursoDestinoId() != null) {
                throw new IllegalArgumentException(
                        "Publicações gerais não devem informar curso de destino");
            }

            publicacao.setCursoDestino(null);
            return;
        }

        if (request.cursoDestinoId() == null) {
            throw new IllegalArgumentException(
                    "Selecione um curso para a publicação específica");
        }

        Curso curso = cursoRepository.findById(request.cursoDestinoId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Curso de destino não encontrado"));

        publicacao.setCursoDestino(curso);
    }

    // O alvo de uma publicação é o curso de destino; as gerais só a moderação institucional alcança
    private boolean modera(PerfilModeracao perfil, Publicacao publicacao) {
        return perfil.pode(MODERAR) || perfil.pode(MODERAR, publicacao.getCursoDestino());
    }

    // Quem modera exclui qualquer publicação ao seu alcance; o autor, a própria,
    // desde que (se for de entidade) ainda possa publicar por ela
    private boolean podeExcluir(Publicacao publicacao, UsuarioAutenticado usuario) {
        return (publicacao.isDoAutor(usuario.id()) && aindaPublicaPelaEntidade(publicacao, usuario))
                || modera(moderacoes.de(usuario), publicacao);
    }

    private boolean aindaPublicaPelaEntidade(Publicacao publicacao, UsuarioAutenticado usuario) {
        return !publicacao.isDaEntidade()
                || (publicacao.getEntidadeAutora() != null
                    && autorizacaoEntidade.temPermissao(
                            usuario, publicacao.getEntidadeAutora().getId(), Permissao.PUBLICAR));
    }

    // Gerais são de todos; as específicas, do autor, dos alunos do curso e de quem modera o curso
    private boolean podeVisualizar(Publicacao publicacao, UsuarioAutenticado usuario) {
        return publicacao.getPublico() == PublicoPublicacao.GERAL
                || publicacao.isDoAutor(usuario.id())
                || alunoDoCurso(usuario, publicacao.getCursoDestino())
                || modera(moderacoes.de(usuario), publicacao);
    }

    private boolean alunoDoCurso(UsuarioAutenticado usuario, Curso curso) {
        return alunoRepository.findByUsuarioId(usuario.id())
                .filter(aluno -> aluno.pertenceAoCurso(curso))
                .isPresent();
    }

    // Publicação específica feita em nome da coordenação, ou editada por quem só a modera,
    // precisa ir para um curso que esse usuário modera
    private void validarAlcance(
            Publicacao publicacao,
            UsuarioAutenticado usuario,
            PerfilModeracao perfil) {

        boolean emNomeDaModeracao = publicacao.getTipoAutor() == TipoAutorPublicacao.COORDENADOR
                || !publicacao.isDoAutor(usuario.id());

        if (emNomeDaModeracao && publicacao.getPublico() == PublicoPublicacao.CURSO_ESPECIFICO) {
            perfil.exigir(MODERAR, publicacao.getCursoDestino(),
                    "Você só pode direcionar publicações aos cursos que coordena");
        }
    }

    private String normalizarTexto(String texto) {
        return texto == null || texto.isBlank()
                ? null
                : texto.trim();
    }

    private void validarConteudo(DTOPublicacaoRequest request) {
        if (request == null
                || request.titulo() == null
                || request.titulo().isBlank()
                || request.conteudo() == null
                || request.conteudo().isBlank()) {
            throw new IllegalArgumentException(
                    "Título e conteúdo são obrigatórios");
        }

        if (request.titulo().trim().length() > 200) {
            throw new IllegalArgumentException(
                    "O título não pode ultrapassar 200 caracteres");
        }
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuário não encontrado"));
    }

    private Publicacao buscarPublicacao(Long id) {
        return publicacaoRepository.findByIdAndAtivaTrue(id)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Publicação não encontrada"));
    }
}
