package de.espend.idea.laravel.symfony.codeInsight.completion;

import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.util.ProcessingContext;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class CompletionContributorParameter {
    private final CompletionParameters completionParameters;

    private final ProcessingContext processingContext;

    private final CompletionResultSet completionResultSet;

    public CompletionContributorParameter(CompletionParameters completionParameters, ProcessingContext processingContext, CompletionResultSet completionResultSet) {
        this.completionParameters = completionParameters;
        this.processingContext = processingContext;
        this.completionResultSet = completionResultSet;
    }

    public CompletionParameters getCompletionParameters() {
        return completionParameters;
    }

    public ProcessingContext getProcessingContext() {
        return processingContext;
    }

    public CompletionResultSet getCompletionResultSet() {
        return completionResultSet;
    }
}
