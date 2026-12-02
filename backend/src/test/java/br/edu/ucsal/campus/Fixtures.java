package br.edu.ucsal.campus;

import br.edu.ucsal.campus.model.Aluno;
import br.edu.ucsal.campus.model.Cargo;
import br.edu.ucsal.campus.model.Liga;
import br.edu.ucsal.campus.model.MembroLiga;
import br.edu.ucsal.campus.model.Professor;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.StatusLiga;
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

    public static Liga liga(Long id) {
        Liga liga = comId(new Liga(), id);
        liga.setNome("Liga " + id);
        liga.setStatus(StatusLiga.APROVADA);
        return liga;
    }

    public static Professor professor(Long usuarioId) {
        Professor professor = comId(new Professor(), usuarioId);
        professor.setUsuario(usuario(usuarioId));
        return professor;
    }

    public static Cargo cargo(Long id, Liga liga, String nome, Permissao... permissoes) {
        Cargo cargo = comId(new Cargo(), id);
        cargo.setLiga(liga);
        cargo.setNome(nome);
        cargo.setPermissoes(Set.of(permissoes));
        return cargo;
    }

    public static Cargo presidencia(Long id, Liga liga) {
        return comId(Cargo.presidenciaDe(liga), id);
    }

    public static MembroLiga membro(Long id, Long usuarioId, Liga liga, Cargo cargo) {
        Aluno aluno = comId(new Aluno(), usuarioId);
        aluno.setUsuario(usuario(usuarioId));

        MembroLiga membro = comId(new MembroLiga(), id);
        membro.setAluno(aluno);
        membro.setLiga(liga);
        membro.setCargo(cargo);
        membro.setStatus(StatusMembro.ATIVO);
        return membro;
    }
}
