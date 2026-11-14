package de.espend.idea.laravel.symfony.codeInsight;

import consulo.language.Language;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public interface GotoCompletionLanguageRegistrar extends GotoCompletionRegistrar {
    boolean support(Language language);
}
