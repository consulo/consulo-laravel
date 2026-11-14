package de.espend.idea.laravel.tests;

import consulo.language.psi.PsiFile;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Upstream ran these tests on a project with real files instead of the light one; the headless project of
 * {@link LaravelLightCodeInsightFixtureTestCase} already has real files, so this base only keeps the file helpers.
 *
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public abstract class LaravelTempCodeInsightFixtureTestCase extends LaravelLightCodeInsightFixtureTestCase {
    protected VirtualFile createFile(String file) {
        return createFile(file, null);
    }

    protected VirtualFile[] createFiles(String... files) {
        List<VirtualFile> virtualFiles = new ArrayList<>();
        for (String file : files) {
            virtualFiles.add(createFile(file));
        }
        return virtualFiles.toArray(new VirtualFile[0]);
    }

    protected VirtualFile createFile(String file, @Nullable String content) {
        PsiFile psiFile = myFixture.addFileToProjectRoot(file, content == null ? "" : content);
        return psiFile.getVirtualFile();
    }
}
