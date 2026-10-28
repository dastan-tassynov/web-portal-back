package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.model.OrleuProgram;
import com.centernit.webportal.model.Subject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Группировка каталога: код из справочника Өрлеу → группа предмета, иначе «Другие курсы». */
class CatalogGroupsTest {

    private static Subject course(String code) {
        Subject s = new Subject();
        s.setProgramCode(code);
        return s;
    }

    private final Map<String, OrleuProgram> programs = Map.of("OP-PHYS-1", program());

    private static OrleuProgram program() {
        OrleuProgram p = new OrleuProgram();
        p.setId(1L);
        p.setCode("OP-PHYS-1");
        p.setSubjectId(42L);
        p.setSubjectRu("Физика");
        p.setSubjectKz("Физика пәні");
        return p;
    }

    @Test
    void courseWithOrleuCodeGoesToSubjectGroup() {
        OrleuProgramService.Group group = OrleuProgramService.groupOf(course(" op-phys-1 "), programs, Language.KZ);
        assertThat(group.getKey()).isEqualTo("S42");
        assertThat(group.getTitle()).isEqualTo("Физика пәні");
    }

    @Test
    void manualCodeGoesToOtherGroup() {
        assertThat(OrleuProgramService.groupOf(course("MY-OWN"), programs, Language.RU).getKey())
                .isEqualTo(OrleuProgramService.OTHER_GROUP);
        assertThat(OrleuProgramService.groupOf(course(null), programs, Language.RU).getKey())
                .isEqualTo(OrleuProgramService.OTHER_GROUP);
    }
}
