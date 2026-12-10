package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.*;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.*;
import br.edu.ucsal.campus.repository.*;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class DisponibilidadeSemanalService {
    private final DisponibilidadeSemanalRepository disponibilidadeRepository;
    private final AlunoRepository alunoRepository;
    public DisponibilidadeSemanalService(DisponibilidadeSemanalRepository disponibilidadeRepository, AlunoRepository alunoRepository) {
        this.disponibilidadeRepository = disponibilidadeRepository; this.alunoRepository = alunoRepository;
    }
    @Transactional(readOnly = true)
    public List<DTODisponibilidadeResponse> listar(UsuarioAutenticado usuario) {
        UsuarioAutenticado.exigir(usuario);
        Aluno aluno = buscarAluno(usuario.id());
        return disponibilidadeRepository.findByAlunoIdOrderByDiaSemanaAscHoraInicioAsc(aluno.getId())
                .stream().map(DTODisponibilidadeResponse::de).toList();
    }
    // Substitui a agenda semanal completa em uma única operação.
    @Transactional
    public List<DTODisponibilidadeResponse> substituir(List<DTODisponibilidadeRequest> itens, UsuarioAutenticado usuario) {
        UsuarioAutenticado.exigir(usuario);
        Aluno aluno = buscarAluno(usuario.id());
        if (itens == null) throw new IllegalArgumentException("Informe a lista de disponibilidades; use [] para limpar a agenda");
        Set<String> intervalos = new HashSet<>();
        Map<java.time.DayOfWeek, List<DTODisponibilidadeRequest>> porDia = new EnumMap<>(java.time.DayOfWeek.class);
        for (DTODisponibilidadeRequest item : itens) {
            if (item == null || item.diaSemana() == null || item.horaInicio() == null || item.horaFim() == null)
                throw new IllegalArgumentException("Dia da semana, hora inicial e hora final são obrigatórios");
            if (!item.horaFim().isAfter(item.horaInicio())) throw new IllegalArgumentException("A hora final deve ser posterior à hora inicial");
            String chave = item.diaSemana()+"|"+item.horaInicio()+"|"+item.horaFim();
            if (!intervalos.add(chave)) throw new IllegalArgumentException("Há disponibilidade duplicada");
            porDia.computeIfAbsent(item.diaSemana(), k -> new ArrayList<>()).add(item);
        }
        for (var dia : porDia.entrySet()) {
            List<DTODisponibilidadeRequest> lista = dia.getValue().stream().sorted(Comparator.comparing(DTODisponibilidadeRequest::horaInicio)).toList();
            for (int i=1;i<lista.size();i++) if (lista.get(i).horaInicio().isBefore(lista.get(i-1).horaFim()))
                throw new IllegalArgumentException("Existem horários sobrepostos em " + dia.getKey());
        }
        disponibilidadeRepository.deleteByAlunoId(aluno.getId());
        List<DisponibilidadeSemanal> novas = itens.stream().map(item -> {
            DisponibilidadeSemanal d = new DisponibilidadeSemanal(); d.setAluno(aluno); d.setDiaSemana(item.diaSemana()); d.setHoraInicio(item.horaInicio()); d.setHoraFim(item.horaFim()); return d;
        }).toList();
        return disponibilidadeRepository.saveAll(novas).stream().map(DTODisponibilidadeResponse::de).toList();
    }
    private Aluno buscarAluno(Long usuarioId) {
        return alunoRepository.findByUsuarioId(usuarioId).orElseThrow(() -> new NaoEncontradoException("Cadastro de aluno não encontrado"));
    }
}
