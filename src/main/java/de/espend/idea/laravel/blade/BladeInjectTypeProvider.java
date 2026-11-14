package de.espend.idea.laravel.blade;

import consulo.language.inject.InjectedLanguageManager;
import consulo.project.Project;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiLanguageInjectionHost;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.collection.ContainerUtil;
import com.jetbrains.php.blade.psi.BladeFileImpl;
import com.jetbrains.php.blade.psi.BladePsiDirective;
import com.jetbrains.php.blade.psi.BladePsiDirectiveParameter;
import com.jetbrains.php.blade.psi.BladePsiLanguageInjectionHost;
import com.jetbrains.php.lang.psi.elements.PhpNamedElement;
import com.jetbrains.php.lang.psi.elements.Variable;
import com.jetbrains.php.lang.psi.resolve.types.PhpType;
import com.jetbrains.php.lang.psi.resolve.types.PhpTypeProvider4;
import consulo.annotation.component.ExtensionImpl;
import de.espend.idea.laravel.LaravelProjectComponent;
import de.espend.idea.laravel.blade.util.BladePsiUtil;
import de.espend.idea.laravel.util.PsiElementUtils;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
@ExtensionImpl
public class BladeInjectTypeProvider implements PhpTypeProvider4 {
    @Override
    public char getKey() {
        return '\u0177';
    }

    @Override
    public @Nullable PhpType getType(PsiElement element) {
        if(!(element instanceof Variable) || !LaravelProjectComponent.isEnabled(element.getProject())){
            return null;
        }

        String name = ((Variable) element).getName();

        PsiFile bladeFile = getHostBladeFileForInjectionIfExists(element);
        if(bladeFile == null) {
            return null;
        }

        PhpType phpType = new PhpType();

        PsiTreeUtil.findChildrenOfType(bladeFile, BladePsiDirective.class).stream()
            .filter(bladePsiDirective -> "@inject".equals(bladePsiDirective.getName()))
            .forEach(bladePsiDirective -> {
                BladePsiDirectiveParameter parameter = PsiTreeUtil.findChildOfType(bladePsiDirective, BladePsiDirectiveParameter.class);
                if(parameter == null) {
                    return;
                }

                List<String> strings = ContainerUtil.map(BladePsiUtil.extractParameters(parameter.getText()), PsiElementUtils::trimQuote);
                if(strings.size() > 1 && name.equals(strings.get(0))) {
                    phpType.add("\\" + StringUtils.stripStart(strings.get(1), "\\"));
                }
            });

        return !phpType.isEmpty() ? phpType : null;
    }

    @Override
    public @Nullable PhpType complete(String expression, Project project) {
        return null;
    }

    @Override
    public @Nullable Collection<? extends PhpNamedElement> getBySignature(String expression, Set<String> visited, int depth, Project project) {
        return null;
    }

    /**
     *  Resolve PHP language injection in Blade
     *
     *  @see com.jetbrains.php.blade.injection.BladeVariableTypeProvider#getHostPhpFileForInjectedIfExists
     */
    @Nullable
    private static BladeFileImpl getHostBladeFileForInjectionIfExists(PsiElement element) {
        PsiFile file = element.getContainingFile();
        InjectedLanguageManager injectedLanguageManager = InjectedLanguageManager.getInstance(element.getProject());
        if (injectedLanguageManager.isInjectedFragment(file)) {
            PsiLanguageInjectionHost host = injectedLanguageManager.getInjectionHost(element);
            if (host instanceof BladePsiLanguageInjectionHost && host.isValidHost()) {
                PsiFile bladeFile = host.getContainingFile();
                if (bladeFile instanceof BladeFileImpl) {
                    return (BladeFileImpl) bladeFile;
                }
            }
        }

        return null;
    }
}
