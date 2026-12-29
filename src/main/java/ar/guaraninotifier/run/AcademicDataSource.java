package ar.guaraninotifier.run;

import ar.guaraninotifier.model.AcademicSnapshot;

@FunctionalInterface
public interface AcademicDataSource {

    AcademicSnapshot fetch();
}
