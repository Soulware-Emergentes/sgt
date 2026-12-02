package lat.soulware.sgt.monitoring.interfaces.events.fieldsheets;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import lat.soulware.sgt.monitoring.application.commands.fieldsheets.FieldSheetCommandService;
import lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent.ReadFieldSheet;
import lat.soulware.sgt.monitoring.domain.model.events.FieldSheetReadingStarted;
import lat.soulware.sgt.shared.interfaces.events.EventHandler;

/** Makes each attempt at reading a field sheet's scan that was started. */
@Component
public class FieldSheetReadingStartedHandler implements EventHandler {

    private final FieldSheetCommandService fieldSheetCommandService;

    public FieldSheetReadingStartedHandler(FieldSheetCommandService fieldSheetCommandService) {
        this.fieldSheetCommandService = fieldSheetCommandService;
    }

    @ApplicationModuleListener
    public void on(FieldSheetReadingStarted event) {
        this.fieldSheetCommandService.read(new ReadFieldSheet(event.fieldSheetId(), event.scanKey()));
    }
}
