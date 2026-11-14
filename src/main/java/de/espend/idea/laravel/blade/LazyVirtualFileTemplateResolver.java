package de.espend.idea.laravel.blade;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.PsiFile;
import de.espend.idea.laravel.blade.util.BladeTemplateUtil;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Resolve template file names and cache the results
 *
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class LazyVirtualFileTemplateResolver {

    private final Map<VirtualFile, Collection<String>> resolvedFiles = new HashMap<>();

    private final Map<String, Collection<VirtualFile>> resolvedStrings = new HashMap<>();

    public Collection<VirtualFile> resolveTemplateName(Project project, String templateName) {
        return resolvedStrings.computeIfAbsent(templateName, template
            -> BladeTemplateUtil.resolveTemplateName(project, template)
        );
    }

    public Collection<String> resolveTemplateName(PsiFile psiFile) {
        return resolveTemplateName(psiFile.getProject(), psiFile.getVirtualFile());
    }

    public Collection<String> resolveTemplateName(Project project, VirtualFile virtualFile) {
        return resolvedFiles.computeIfAbsent(virtualFile, file
            -> BladeTemplateUtil.resolveTemplateName(project, file)
        );
    }
}
