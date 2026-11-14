package de.espend.idea.laravel.tests.blade;

import org.junit.jupiter.api.Test;

import consulo.language.pattern.PlatformPatterns;
import com.jetbrains.php.blade.BladeFileType;
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression;
import de.espend.idea.laravel.tests.LaravelLightCodeInsightFixtureTestCase;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 *
 * @see de.espend.idea.laravel.blade.BladeDirectiveReferences
 */
public class BladeDirectiveReferencesTest extends LaravelLightCodeInsightFixtureTestCase {

    public void setUp() throws Exception {
        super.setUp();
        myFixture.copyFileToProject("lang.php", "app/lang/fr/foo.php");
        myFixture.copyFileToProject("classes.php");
    }

    protected String getTestDataPath() {
        return "src/test/java/de/espend/idea/laravel/tests/blade/fixtures";
    }

    @Test

    public void testLangDirectoryReferences() {
        assertCompletionContains(
            BladeFileType.INSTANCE,
            "@lang('<caret>')",
            "foo.between.numeric", "foo.sub-title", "foo.title"
        );

        assertNavigationMatch(
            BladeFileType.INSTANCE,
            "@lang('foo.between.numeric<caret>')",
            PlatformPatterns.psiElement(StringLiteralExpression.class).inFile(PlatformPatterns.psiFile().withName("foo.php"))
        );
    }

    /*
    We need to skip this test; caret host injection not working in this case
    @Test
    public void testInjectProvidesNavigation() {
        assertNavigationMatch(
            BladeFileType.INSTANCE,
            "@inject('foobar', 'Foobar<caret>\\Bar')",
            PlatformPatterns.psiElement(PhpClass.class).withName("Bar")
        );
    }
    */
}
