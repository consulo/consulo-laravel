package de.espend.idea.laravel.asset;

import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.icon.IconDescriptorUpdaters;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.project.Project;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.util.VirtualFileVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class AssetUtil {
    private static final String[] FOLDERS = new String[] {
        "public"
    };

    public static Collection<LookupElement> getLookupElements(Project project) {
        Collection<LookupElement> lookupElements = new ArrayList<>();

        PsiManager psiManager = PsiManager.getInstance(project);

        for (String folder : FOLDERS) {
            VirtualFile assetDir = VirtualFileUtil.findRelativeFile(project.getBaseDir(), folder);
            if(assetDir == null) {
                continue;
            }

            VirtualFileUtil.visitChildrenRecursively(assetDir, new VirtualFileVisitor() {
                @Override
                public boolean visitFile(VirtualFile virtualFile) {
                    if(virtualFile.isDirectory()) {
                        return true;
                    }

                    String filename = VirtualFileUtil.getRelativePath(virtualFile, assetDir, '/');
                    if(filename == null || filename.startsWith(".")) {
                        return true;
                    }

                    PsiFile psiFile = psiManager.findFile(virtualFile);
                    if(psiFile != null) {
                        LookupElementBuilder lookupElementBuilder = LookupElementBuilder.create(filename);
                        lookupElementBuilder = lookupElementBuilder.withIcon(IconDescriptorUpdaters.getIcon(psiFile, 0));

                        lookupElements.add(lookupElementBuilder);
                    }

                    return true;
                }
            });
        }

        return lookupElements;
    }

    /**
     * Provide targets for given assets. Mainly inside "/public" folder of root
     */
    public static Collection<VirtualFile> resolveAsset(Project project, String asset) {
        // normalize path
        String path = asset
            .replace("\\", "/")
            .replaceAll("/+", "/");

        return Stream.of(FOLDERS)
            .map(folder -> VirtualFileUtil.findRelativeFile(project.getBaseDir(), folder))
            .filter(Objects::nonNull)
            .map(relativeFile -> VirtualFileUtil.findRelativeFile(relativeFile, path.split("/")))
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    }
}
