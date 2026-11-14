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
import com.jetbrains.php.lang.psi.PhpFile;
import de.espend.idea.laravel.translation.utils.TranslationUtil;
import de.espend.idea.laravel.util.ArrayReturnPsiRecursiveVisitor;

import java.util.Map;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
@ExtensionImpl
public class TranslationKeyStubIndex extends FileBasedIndexExtension<String, Void> {

    public static final ID<String, Void> KEY = ID.create("de.espend.idea.laravel.translation_keys");

    @Override
    public ID<String, Void> getName() {
        return KEY;
    }

    @Override
    public DataIndexer<String, Void, FileContent> getIndexer() {
        return fileContent -> {

            final Map<String, Void> map = new HashMap<>();

            PsiFile psiFile = fileContent.getPsiFile();
            if(!(psiFile instanceof PhpFile)) {
                return map;
            }

            String namespace = TranslationUtil.getNamespaceFromFilePath(fileContent.getFile().getPath());
            if(namespace == null) {
                return map;
            }

            psiFile.acceptChildren(new ArrayReturnPsiRecursiveVisitor(
                namespace, (key, psiKey, isRootElement) -> map.put(key, null))
            );

            return map;
        };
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
        return 2;
    }
}
