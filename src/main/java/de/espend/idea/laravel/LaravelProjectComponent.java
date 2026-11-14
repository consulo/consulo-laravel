package de.espend.idea.laravel;

import consulo.language.psi.PsiElement;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import org.jspecify.annotations.Nullable;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class LaravelProjectComponent {
    /**
     * Laravel is enabled if any module of the project has the Laravel module extension
     */
    public static boolean isEnabled(@Nullable Project project) {
        return project != null && LaravelSettings.findProjectExtension(project) != null;
    }

    public static boolean isEnabled(@Nullable PsiElement psiElement) {
        return psiElement != null && isEnabled(psiElement.getProject());
    }

    public static boolean isEnabledForIndex(@Nullable Project project) {
        if (project == null) {
            return false;
        }

        if (isEnabled(project)) {
            return true;
        }

        VirtualFile baseDir = project.getBaseDir();
        return VirtualFileUtil.findRelativeFile(baseDir, "vendor", "laravel") != null;
    }
}
