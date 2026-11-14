package de.espend.idea.laravel.translation;

import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.Language;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.FileBasedIndex;
import com.jetbrains.php.lang.PhpFileType;
import com.jetbrains.php.lang.PhpLanguage;
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression;
import de.espend.idea.laravel.LaravelIcons;
import de.espend.idea.laravel.LaravelProjectComponent;
import de.espend.idea.laravel.LaravelSettings;
import de.espend.idea.laravel.blade.util.BladePsiUtil;
import de.espend.idea.laravel.stub.TranslationKeyStubIndex;
import de.espend.idea.laravel.stub.processor.CollectProjectUniqueKeys;
import de.espend.idea.laravel.translation.utils.TranslationUtil;
import de.espend.idea.laravel.util.ArrayReturnPsiRecursiveVisitor;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionLanguageRegistrar;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionProvider;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionRegistrarParameter;
import de.espend.idea.laravel.symfony.codeInsight.utils.PhpElementsUtil;
import de.espend.idea.laravel.symfony.util.MethodMatcher;
import org.apache.commons.lang3.StringUtils;

import java.util.*;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class TranslationReferences implements GotoCompletionLanguageRegistrar {

    private static MethodMatcher.CallToSignature[] TRANSLATION_KEY = new MethodMatcher.CallToSignature[] {
        new MethodMatcher.CallToSignature("\\Illuminate\\Translation\\Translator", "get"),
        new MethodMatcher.CallToSignature("\\Illuminate\\Translation\\Translator", "has"),
        new MethodMatcher.CallToSignature("\\Illuminate\\Translation\\Translator", "choice"),
        new MethodMatcher.CallToSignature("\\Illuminate\\Translation\\Translator", "transChoice"),
    };

    @Override
    public void register(GotoCompletionRegistrarParameter registrar) {
        registrar.register(PlatformPatterns.psiElement(), psiElement -> {
            if(psiElement == null || !LaravelProjectComponent.isEnabled(psiElement)) {
                return null;
            }

            PsiElement parent = psiElement.getParent();
            if(parent != null && (
                MethodMatcher.getMatchedSignatureWithDepth(parent, TRANSLATION_KEY) != null || PhpElementsUtil.isFunctionReference(parent, 0, "trans", "__", "trans_choice")
            )) {
                return new TranslationKey(parent);
            }

            // for blade @lang directive
            if(BladePsiUtil.isDirectiveWithInstance(psiElement, "Illuminate\\Support\\Facades\\Lang", "get")) {
                return new TranslationKey(psiElement);
            }

            return null;
        });
    }

    @Override
    public boolean support(Language language) {
        return PhpLanguage.INSTANCE == language;
    }

    public static class TranslationKey extends GotoCompletionProvider {

        public TranslationKey(PsiElement element) {
            super(element);
        }

        @Override
        public Collection<LookupElement> getLookupElements() {

            final Collection<LookupElement> lookupElements = new ArrayList<>();

            CollectProjectUniqueKeys ymlProjectProcessor = new CollectProjectUniqueKeys(getProject(), TranslationKeyStubIndex.KEY);
            FileBasedIndex.getInstance().processAllKeys(TranslationKeyStubIndex.KEY, ymlProjectProcessor, getProject());
            for(String key: ymlProjectProcessor.getResult()) {
                lookupElements.add(LookupElementBuilder.create(key).withIcon(LaravelIcons.TRANSLATION));
            }

            return lookupElements;
        }

        @Override
        public Collection<PsiElement> getPsiTargets(StringLiteralExpression element) {

            final String contents = element.getContents();
            if(StringUtils.isBlank(contents)) {
                return Collections.emptyList();
            }

            final String priorityTemplate = "/" + LaravelSettings.getInstance(element.getProject()).getMainLanguage() + "/";

            final Set<PsiElement> priorityTargets = new LinkedHashSet<>();
            final Set<PsiElement> targets = new LinkedHashSet<>();

            FileBasedIndex.getInstance().getFilesWithKey(TranslationKeyStubIndex.KEY, Collections.singleton(contents), virtualFile -> {
                PsiFile psiFileTarget = PsiManager.getInstance(getProject()).findFile(virtualFile);
                if(psiFileTarget == null) {
                    return true;
                }

                String namespace = TranslationUtil.getNamespaceFromFilePath(virtualFile.getPath());
                if(namespace == null) {
                    return true;
                }

                psiFileTarget.acceptChildren(new ArrayReturnPsiRecursiveVisitor(namespace, (key, psiKey, isRootElement) -> {
                    if(!isRootElement && key.equalsIgnoreCase(contents)) {
                        if(virtualFile.getPath().contains(priorityTemplate)) {
                            priorityTargets.add(psiKey);
                        } else {
                            targets.add(psiKey);
                        }
                    }
                }));

                return true;
            }, GlobalSearchScope.getScopeRestrictedByFileTypes(GlobalSearchScope.allScope(getProject()), PhpFileType.INSTANCE));

            priorityTargets.addAll(targets);
            return priorityTargets;
        }

    }

}
