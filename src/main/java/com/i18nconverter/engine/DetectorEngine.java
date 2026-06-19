package com.i18nconverter.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.i18nconverter.detector.AnnotationMessageDetector;
import com.i18nconverter.detector.ConcatenationDetector;
import com.i18nconverter.detector.MailSubjectDetector;
import com.i18nconverter.detector.MessageCandidate;
import com.i18nconverter.detector.MessageDetector;
import com.i18nconverter.detector.ResponseEntityMessageDetector;
import com.i18nconverter.detector.StringFormatDetector;
import com.i18nconverter.scanner.SourceFile;

/**
 * Menjalankan seluruh detector terhadap source file.
 */
public class DetectorEngine {

    private final List<MessageDetector> detectors;

    public DetectorEngine() {
        this.detectors = new ArrayList<>();
        this.detectors.add(new ResponseEntityMessageDetector());
        this.detectors.add(new AnnotationMessageDetector());
        this.detectors.add(new MailSubjectDetector());
        this.detectors.add(new ConcatenationDetector());
        this.detectors.add(new StringFormatDetector());
    }

    public DetectorEngine(List<MessageDetector> customDetectors) {
        this.detectors = new ArrayList<>(customDetectors);
    }

    public List<MessageCandidate> detect(SourceFile sourceFile) {
        List<MessageCandidate> results = new ArrayList<>();
        for (MessageDetector detector : detectors) {
            results.addAll(detector.detect(sourceFile.getRelativePath(), sourceFile.getContent()));
        }
        results.sort(Comparator
                .comparing(MessageCandidate::getFilePath)
                .thenComparingInt(MessageCandidate::getLineNumber));
        return results;
    }

    public List<MessageCandidate> detectAll(List<SourceFile> sourceFiles) {
        List<MessageCandidate> results = new ArrayList<>();
        for (SourceFile sourceFile : sourceFiles) {
            results.addAll(detect(sourceFile));
        }
        results.sort(Comparator
                .comparing(MessageCandidate::getFilePath)
                .thenComparingInt(MessageCandidate::getLineNumber));
        return results;
    }

    public List<MessageDetector> getDetectors() {
        return new ArrayList<>(detectors);
    }
}
