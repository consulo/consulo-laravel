package de.espend.idea.laravel.stub;

import consulo.annotation.component.ExtensionImpl;
import consulo.index.io.ID;
import consulo.index.io.DataIndexer;
import java.util.HashMap;

import consulo.language.psi.PsiFile;
import consulo.language.psi.stub.*;
import consulo.index.io.data.DataExternalizer;
import consulo.index.io.EnumeratorStringDescriptor;
import consulo.index.io.KeyDescriptor;
import consulo.index.io.VoidDataExternalizer;
import com.jetbrains.php.lang.PhpFileType;
import de.espend.idea.laravel.routing.utils.RoutingUtil;

import java.util.Collections;
import java.util.Map;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
@ExtensionImpl
public class RouteIndexExtension extends FileBasedIndexExtension<String, Void> {

    public static final ID<String, Void> KEY = ID.create("de.espend.idea.laravel.routes");

    @Override
    public ID<String, Void> getName() {
        return KEY;
    }

    @Override
    public DataIndexer<String, Void, FileContent> getIndexer() {
        return fileContent -> {

            PsiFile psiFile = fileContent.getPsiFile();
            if(!isValidFileName(fileContent)) {
                return Collections.emptyMap();
            }

            Map<String, Void> map = new HashMap<>();

            for (String s : RoutingUtil.getRoutesAsNames(psiFile)) {
                map.put(s, null);
            }

            return map;
        };
    }

    private boolean isValidFileName(FileContent psiFile) {
        if("routes.php".equals(psiFile.getFileName())) {
            return true;
        }

        return psiFile.getFile().getPath()
            .matches(".*/routes/(?:.+[/]+?)?([^/]+.\\w{1,4})$");
    }

    @Override
    public KeyDescriptor<String> getKeyDescriptor() {
        return EnumeratorStringDescriptor.INSTANCE;
    }

    @Override
    public DataExternalizer<Void> getValueExternalizer() {
        return VoidDataExternalizer.INSTANCE;
    }

    @Override
    public FileBasedIndex.InputFilter getInputFilter() {
        return (project, file) -> file.getFileType() == PhpFileType.INSTANCE;
    }

    @Override
    public boolean dependsOnFileContent() {
        return true;
    }

    @Override
    public int getVersion() {
        return 1;
    }
}
