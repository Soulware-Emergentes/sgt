package lat.soulware.sgt.monitoring.application.commands.fieldsheets.handlers;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent.ReadFieldSheet;
import lat.soulware.sgt.monitoring.domain.model.aggregates.FieldSheet;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReadingOutcome;
import lat.soulware.sgt.monitoring.domain.repositories.FieldSheetRepository;
import lat.soulware.sgt.monitoring.domain.services.FieldSheetReader;
import lat.soulware.sgt.shared.application.commands.handlers.CommandHandler;

/**
 * Makes one attempt at reading a field sheet's scan and records how it went. The scan is read before
 * the field sheet is loaded: reading takes seconds, and loading after it keeps a review made
 * meanwhile from being overwritten by the state loaded before it.
 */
@Service
@Transactional
public class ReadFieldSheetHandler implements CommandHandler {

    private final FieldSheetRepository fieldSheetRepository;
    private final FieldSheetReader fieldSheetReader;

    public ReadFieldSheetHandler(FieldSheetRepository fieldSheetRepository, FieldSheetReader fieldSheetReader) {
        this.fieldSheetRepository = fieldSheetRepository;
        this.fieldSheetReader = fieldSheetReader;
    }

    public void handle(ReadFieldSheet command) {
        ReadingOutcome outcome = this.fieldSheetReader.read(command.scanKey());

        FieldSheet fieldSheet = this.fieldSheetRepository.getById(command.fieldSheetId());
        fieldSheet.recordReadingAttempt(outcome);
        this.fieldSheetRepository.save(fieldSheet);
    }
}
