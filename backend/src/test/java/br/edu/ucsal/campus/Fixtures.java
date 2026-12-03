package br.edu.ucsal.campus;

import br.edu.ucsal.campus.model.Aluno;
import br.edu.ucsal.campus.model.Cargo;
import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.Professor;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.StatusEntidade;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;

/** Montagem de entidades para testes unitários (sem banco). */
public final class Fixtures {

    private Fixtures() {}

    public static <T> T comId(T entidade, Long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }

    public static UsuarioAutenticado logado(Long id, Papel... papeis) {
        return new UsuarioAutenticado(id, "u" + id + "@ucsal.edu.br", Set.of(papeis));
    }

    public static Usuario usuario(Long id) {
        Usuario usuario = comId(new Usuario(), id);
        usuario.setNome("Usuário " + id);
        usuario.setEmail("u" + id + "@ucsal.edu.br");
        return usuario;
    }

    public static EntidadeEstudantil entidade(Long id) {
        EntidadeEstudantil entidade = comId(new EntidadeEstudantil(), id);
        entidade.setNome("Entidade " + id);
        entidade.setStatus(StatusEntidade.APROVADA);
        return entidade;
    }

    public static Curso curso(Long id) {
        Curso curso = comId(new Curso("Curso " + id), id);
        return curso;
    }

    public static EntidadeEstudantil entidadeDoCurso(Long id, Curso curso) {
        EntidadeEstudantil entidade = entidade(id);
        entidade.setCurso(curso);
        return entidade;
    }

    public static Professor professor(Long usuarioId) {
        Professor professor = comId(new Professor(), usuarioId);
        professor.setUsuario(usuario(usuarioId));
        return professor;
    }

    public static Cargo cargo(Long id, EntidadeEstudantil entidade, String nome, Permissao... permissoes) {
        Cargo cargo = comId(new Cargo(), id);
        cargo.setEntidade(entidade);
        cargo.setNome(nome);
        cargo.setPermissoes(Set.of(permissoes));
        return cargo;
    }

    public static Cargo presidencia(Long id, EntidadeEstudantil entidade) {
        return comId(Cargo.presidenciaDe(entidade), id);
    }

    public static MembroEntidade membro(Long id, Long usuarioId, EntidadeEstudantil entidade, Cargo cargo) {
        Aluno aluno = comId(new Aluno(), usuarioId);
        aluno.setUsuario(usuario(usuarioId));

        MembroEntidade membro = comId(new MembroEntidade(), id);
        membro.setAluno(aluno);
        membro.setEntidade(entidade);
        membro.setCargo(cargo);
        membro.setStatus(StatusMembro.ATIVO);
        return membro;
    }
}
