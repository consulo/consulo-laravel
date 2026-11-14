package de.espend.idea.laravel.util;

import consulo.project.Project;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import consulo.virtualFileSystem.VirtualFile;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class VfsExUtil {
    public static String getRelativeProjectPath(Project project, VirtualFile virtualFile) {
        return VirtualFileUtil.getRelativePath(virtualFile, project.getBaseDir());
    }
}
