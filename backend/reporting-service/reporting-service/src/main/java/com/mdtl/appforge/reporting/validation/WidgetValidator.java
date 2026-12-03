package com.mdtl.appforge.reporting.validation;

import com.mdtl.appforge.reporting.constants.WidgetType;
import com.mdtl.appforge.reporting.dto.request.WidgetConfig;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class WidgetValidator implements ConstraintValidator<ValidWidget, WidgetConfig> {

    @Override
    public boolean isValid(WidgetConfig w, ConstraintValidatorContext ctx) {
        if (w == null || w.type() == null) {
            return true; // @NotNull on type reports that
        }
        String error = check(w);
        if (error == null) {
            return true;
        }
        ctx.disableDefaultConstraintViolation();
        ctx.buildConstraintViolationWithTemplate(error).addConstraintViolation();
        return false;
    }

    /** @return null when valid, otherwise a message. Public so services can reuse it. */
    public static String check(WidgetConfig w) {
        if ((w.reportId() == null) == (w.queryId() == null)) {
            return "widget '" + w.id() + "' needs exactly one of reportId or queryId";
        }
        boolean chart = w.type() == WidgetType.BAR || w.type() == WidgetType.LINE || w.type() == WidgetType.PIE;
        if (chart && (w.labelField() == null || w.labelField().isBlank())) {
            return "chart widget '" + w.id() + "' needs labelField";
        }
        if (chart && w.seriesFields().isEmpty() && w.aggregate() != com.mdtl.appforge.reporting.constants.AggregateFunction.COUNT) {
            return "chart widget '" + w.id() + "' needs valueField or valueFields";
        }
        return null;
    }
}
