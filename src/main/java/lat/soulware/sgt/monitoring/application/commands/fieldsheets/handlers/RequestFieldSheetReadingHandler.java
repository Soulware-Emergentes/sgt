package lat.soulware.sgt.monitoring.application.commands.fieldsheets.handlers;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent.RequestFieldSheetReading;
import lat.soulware.sgt.monitoring.domain.model.aggregates.FieldSheet;
import lat.soulware.sgt.monitoring.domain.repositories.FieldSheetRepository;
import lat.soulware.sgt.shared.application.commands.handlers.CommandHandler;

/** Starts a field sheet's reading by hand, from its first attempt. */
@Service
@Transactional
public class RequestFieldSheetReadingHandler implements CommandHandler {

    private final FieldSheetRepository fieldSheetRepository;

    public RequestFieldSheetReadingHandler(FieldSheetRepository fieldSheetRepository) {
        this.fieldSheetRepository = fieldSheetRepository;
    }

    public void handle(RequestFieldSheetReading command) {
        FieldSheet fieldSheet = this.fieldSheetRepository.getById(command.fieldSheetId());
        fieldSheet.requestReading();
        this.fieldSheetRepository.save(fieldSheet);
    }
}
