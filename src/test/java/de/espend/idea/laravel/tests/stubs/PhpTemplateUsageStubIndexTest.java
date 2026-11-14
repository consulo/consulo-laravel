package de.espend.idea.laravel.tests.stubs;

import org.junit.jupiter.api.Test;

import de.espend.idea.laravel.stub.PhpTemplateUsageStubIndex;
import de.espend.idea.laravel.tests.LaravelLightCodeInsightFixtureTestCase;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 * @see de.espend.idea.laravel.stub.PhpTemplateUsageStubIndex
 */
public class PhpTemplateUsageStubIndexTest extends LaravelLightCodeInsightFixtureTestCase {

    @Override
    public void setUp() throws Exception {
        super.setUp();
        myFixture.copyFileToProject("views.php");
    }

    protected String getTestDataPath() {
        return "src/test/java/de/espend/idea/laravel/tests/stubs/fixtures";
    }

    @Test

    public void testThatViewInIndex() {
        assertIndexContains(PhpTemplateUsageStubIndex.KEY,
            "foobar", "foobar_car", "foo/bar", "foo/bar_cat"
        );
    }
}
