package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.*;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.*;
import br.edu.ucsal.campus.model.enums.SituacaoAcademica;
import br.edu.ucsal.campus.repository.*;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
public class VagaEstagioService {
 private final VagaEstagioRepository vagaRepository; private final AlunoRepository alunoRepository;
 public VagaEstagioService(VagaEstagioRepository vagaRepository, AlunoRepository alunoRepository){this.vagaRepository=vagaRepository;this.alunoRepository=alunoRepository;}
 @Transactional(readOnly=true) public List<DTOVagaEstagioResponse> listar(UsuarioAutenticado usuario){validarElegibilidade(usuario); return vagaRepository.listarDisponiveis(LocalDate.now()).stream().map(DTOVagaEstagioResponse::de).toList();}
 @Transactional(readOnly=true) public DTOVagaEstagioResponse buscar(Long id, UsuarioAutenticado usuario){validarElegibilidade(usuario); VagaEstagio v=vagaRepository.findById(id).filter(VagaEstagio::isAtiva).filter(x->x.getDataLimite()==null||!x.getDataLimite().isBefore(LocalDate.now())).orElseThrow(()->new NaoEncontradoException("Vaga não encontrada ou encerrada")); return DTOVagaEstagioResponse.de(v);}
 @Transactional public DTOVagaEstagioResponse criar(DTOVagaEstagioRequest r){validar(r); VagaEstagio v=new VagaEstagio(); aplicar(v,r); return DTOVagaEstagioResponse.de(vagaRepository.save(v));}
 @Transactional public DTOVagaEstagioResponse atualizar(Long id, DTOVagaEstagioRequest r){validar(r); VagaEstagio v=vagaRepository.findById(id).orElseThrow(()->new NaoEncontradoException("Vaga não encontrada")); aplicar(v,r); return DTOVagaEstagioResponse.de(vagaRepository.save(v));}
 @Transactional public void excluir(Long id){VagaEstagio v=vagaRepository.findById(id).orElseThrow(()->new NaoEncontradoException("Vaga não encontrada")); v.setAtiva(false); vagaRepository.save(v);}
 private void validarElegibilidade(UsuarioAutenticado usuario){UsuarioAutenticado.exigir(usuario); if(!usuario.isAluno()) throw new AccessDeniedException("A consulta de vagas de estágio é exclusiva para alunos elegíveis"); Aluno a=alunoRepository.findByUsuarioId(usuario.id()).orElseThrow(()->new NaoEncontradoException("Cadastro de aluno não encontrado")); if(a.getSituacao()!=SituacaoAcademica.EM_ANDAMENTO) throw new AccessDeniedException("Somente alunos com situação acadêmica EM_ANDAMENTO podem consultar vagas de estágio");}
 private void validar(DTOVagaEstagioRequest r){if(r==null||r.titulo()==null||r.titulo().isBlank()||r.empresa()==null||r.empresa().isBlank()||r.descricao()==null||r.descricao().isBlank()||r.linkInscricao()==null||r.linkInscricao().isBlank()) throw new IllegalArgumentException("Título, empresa, descrição e link de inscrição são obrigatórios"); if(r.dataLimite()!=null&&r.dataLimite().isBefore(LocalDate.now())) throw new IllegalArgumentException("A data limite não pode estar no passado"); if(!(r.linkInscricao().startsWith("https://")||r.linkInscricao().startsWith("http://"))) throw new IllegalArgumentException("O link de inscrição deve ser uma URL HTTP ou HTTPS");}
 private void aplicar(VagaEstagio v, DTOVagaEstagioRequest r){v.setTitulo(r.titulo().trim());v.setEmpresa(r.empresa().trim());v.setDescricao(r.descricao().trim());v.setLocalidade(r.localidade());v.setModalidade(r.modalidade());v.setLinkInscricao(r.linkInscricao().trim());v.setDataLimite(r.dataLimite());v.setAtiva(true);}
}
