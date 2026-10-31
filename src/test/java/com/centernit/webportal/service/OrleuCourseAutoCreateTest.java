package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.model.OrleuProgram;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.repository.OrleuProgramRepository;
import com.centernit.webportal.repository.SubjectRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrleuCourseAutoCreateTest {

    private final OrleuProgramRepository programs = mock(OrleuProgramRepository.class);
    private final SubjectRepository subjects = mock(SubjectRepository.class);
    private final OrleuProgramService service = new OrleuProgramService(
            programs, subjects, mock(OrleuClient.class), new AppProperties(), Clock.systemUTC());

    @Test
    void createsCourseOnlyForNewEnabledPrograms() {
        Subject manual = new Subject();
        manual.setProgramCode(" op-phys-001 "); // заведён вручную — второй курс не нужен
        when(subjects.findAll()).thenReturn(List.of(manual));
        when(subjects.existsByTitle("Эксперимент на уроках физики")).thenReturn(true);
        when(programs.findAll()).thenReturn(List.of(
                program("OP-PHYS-001", "Физика 1", true),
                program("OP-PHYS-002", "Эксперимент на уроках физики", true),
                program("OP-OFF-003", "Выключенная программа", false)));

        int created = service.createMissingCourses();

        assertThat(created).isEqualTo(1);
        ArgumentCaptor<Subject> saved = ArgumentCaptor.forClass(Subject.class);
        verify(subjects, times(1)).save(saved.capture());
        Subject course = saved.getValue();
        assertThat(course.getProgramCode()).isEqualTo("OP-PHYS-002");
        assertThat(course.getTitle()).isEqualTo("Эксперимент на уроках физики (OP-PHYS-002)"); // название занято
        assertThat(course.getLanguage()).isEqualTo("RU");
        assertThat(course.getHours()).isEqualTo(80);
        assertThat(course.getPrice()).isEqualByComparingTo(new BigDecimal("18000"));
    }

    private static OrleuProgram program(String code, String name, boolean enabled) {
        OrleuProgram p = new OrleuProgram();
        p.setCode(code);
        p.setName(name);
        p.setEnabled(enabled);
        return p;
    }
}
