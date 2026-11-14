package de.espend.idea.laravel.blade;

import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.editor.completion.lookup.LookupElementPresentation;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiLanguageInjectionHost;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.FileBasedIndex;
import com.jetbrains.php.blade.BladeFileType;
import com.jetbrains.php.blade.BladeLanguage;
import com.jetbrains.php.blade.psi.BladeDirectiveElementType;
import com.jetbrains.php.blade.psi.BladePsiLanguageInjectionHost;
import com.jetbrains.php.blade.psi.BladeTokenTypes;
import com.jetbrains.php.lang.psi.elements.MethodReference;
import com.jetbrains.php.lang.psi.elements.ParameterList;
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression;
import de.espend.idea.laravel.LaravelIcons;
import de.espend.idea.laravel.LaravelProjectComponent;
import de.espend.idea.laravel.blade.util.BladePsiUtil;
import de.espend.idea.laravel.blade.util.BladeTemplateUtil;
import de.espend.idea.laravel.stub.BladeCustomDirectivesStubIndex;
import de.espend.idea.laravel.stub.processor.BladeCustomDirectivesVisitor;
import de.espend.idea.laravel.stub.processor.CollectProjectUniqueKeys;
import de.espend.idea.laravel.util.PsiElementUtils;
import de.espend.idea.laravel.view.ViewCollector;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionProvider;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionRegistrar;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionRegistrarParameter;
import de.espend.idea.laravel.symfony.codeInsight.utils.PhpElementsUtil;
import org.apache.commons.lang3.StringUtils;

import consulo.ui.image.Image;
import java.util.*;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class BladeDirectiveReferences implements GotoCompletionRegistrar {

    @Override
    public void register(GotoCompletionRegistrarParameter registrar) {
        registrar.register(PlatformPatterns.psiElement(), psiElement -> {
            if(psiElement == null || !LaravelProjectComponent.isEnabled(psiElement)) {
                return null;
            }

            if(BladePsiUtil.isDirective(psiElement, BladeTokenTypes.SECTION_DIRECTIVE)) {
                return new BladeSectionGotoCompletionProvider(psiElement, BladeTokenTypes.SECTION_DIRECTIVE, BladeTokenTypes.YIELD_DIRECTIVE);
            }

            return null;

        });

        // @extends('extends.bade')
        // @include('include.include')
        registrar.register(PlatformPatterns.psiElement().inVirtualFile(PlatformPatterns.virtualFile().withName(PlatformPatterns.string().endsWith("blade.php"))), psiElement -> {
            if(psiElement == null || !LaravelProjectComponent.isEnabled(psiElement)) {
                return null;
            }

            if(isDirectiveWithName(psiElement, "make")) {
                return new BladeExtendGotoProvider(psiElement);
            }

            return null;

        });

        // @push('my_stack')
        registrar.register(PlatformPatterns.psiElement().inVirtualFile(PlatformPatterns.virtualFile().withName(PlatformPatterns.string().endsWith("blade.php"))), psiElement -> {
            if(psiElement == null || !LaravelProjectComponent.isEnabled(psiElement)) {
                return null;
            }

            if(BladePsiUtil.isDirective(psiElement, BladeTokenTypes.PUSH_DIRECTIVE)) {
                return new BladeSectionGotoCompletionProvider(psiElement, BladeTokenTypes.STACK_DIRECTIVE);
            }

            return null;
        });

        // @inject('metrics', 'App\Services\MetricsService')
        registrar.register(BladePattern.getDirectiveParameterPattern("inject"), psiElement -> {
            if(psiElement == null || !LaravelProjectComponent.isEnabled(psiElement)) {
                return null;
            }

            return new MyInjectedClassGotoCompletionProvider(psiElement);
        });

        registrar.register(PlatformPatterns.psiElement().withLanguage(BladeLanguage.INSTANCE)
                .withElementType(BladeTokenTypes.CUSTOM_DIRECTIVE), psiElement -> {
            if(psiElement == null || !LaravelProjectComponent.isEnabled(psiElement)) {
                return null;
            }

            return new CustomDirectivesGotoCompletionProvider(psiElement);
        });
    }

    private boolean isDirectiveWithName(PsiElement psiElement, String directiveName) {
        PsiElement stringLiteral = psiElement.getParent();
        if(stringLiteral instanceof StringLiteralExpression) {
            PsiElement parameterList = stringLiteral.getParent();
            if(parameterList instanceof ParameterList) {
                PsiElement methodReference = parameterList.getParent();
                if(methodReference instanceof MethodReference) {
                    String name = ((MethodReference) methodReference).getName();
                    if(name != null && name.equalsIgnoreCase(directiveName)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private static class BladeExtendGotoProvider extends GotoCompletionProvider {

        BladeExtendGotoProvider(PsiElement element) {
            super(element);
        }

        @Override
        public Collection<LookupElement> getLookupElements() {

            final List<LookupElement> lookupElementList = new ArrayList<>();

            final Image icon = BladeFileType.INSTANCE.getIcon();

            ViewCollector.visitFile(getProject(), (virtualFile, name) ->
                lookupElementList.add(LookupElementBuilder.create(name).withIcon(icon))
            );

            return lookupElementList;
        }

        @Override
        public Collection<PsiElement> getPsiTargets(StringLiteralExpression element) {
            // disable this, is in core but not really nice
            // if we enable this, Blade path goto is not possible, without a filter on "." prefix
            /* if(true == true) {
                return Collections.emptyList();
            } */

            String contents = element.getContents();
            if(StringUtils.isBlank(contents)) {
                return Collections.emptyList();
            }

            return new ArrayList<>(PsiElementUtils.convertVirtualFilesToPsiFiles(
                getProject(),
                BladeTemplateUtil.resolveTemplateName(getProject(), contents)
            ));
        }
    }

    private static class BladeSectionGotoCompletionProvider extends GotoCompletionProvider {
        private final BladeDirectiveElementType[] visitElements;

        BladeSectionGotoCompletionProvider(PsiElement element, BladeDirectiveElementType... visitElements) {
            super(element);
            this.visitElements = visitElements;
        }

        @Override
        public Collection<LookupElement> getLookupElements() {

            final List<LookupElement> lookupElementList = new ArrayList<>();

            PsiLanguageInjectionHost host = InjectedLanguageManager.getInstance(getProject()).getInjectionHost(getElement());
            if (!(host instanceof BladePsiLanguageInjectionHost)) {
                return Collections.emptyList();
            }

            final Set<String> uniqueSet = new HashSet<>();
            BladeTemplateUtil.visitUpPath(host.getContainingFile(), 10, parameter -> {
                if (!uniqueSet.contains(parameter.getContent())) {
                    uniqueSet.add(parameter.getContent());

                    LookupElementBuilder lookupElement = LookupElementBuilder.create(parameter.getContent()).withIcon(LaravelIcons.LARAVEL);

                    for(String templateName: BladeTemplateUtil.resolveTemplateName(parameter.getPsiElement().getContainingFile())) {

                        lookupElement = lookupElement.withTypeText(templateName, true);

                        if(parameter.getElementType() == BladeTokenTypes.SECTION_DIRECTIVE) {
                            lookupElement = lookupElement.withTailText("(section)", true);
                        } else if(parameter.getElementType() == BladeTokenTypes.YIELD_DIRECTIVE) {
                            lookupElement = lookupElement.withTailText("(yield)", true);
                        } else if(parameter.getElementType() == BladeTokenTypes.STACK_DIRECTIVE) {
                            lookupElement = lookupElement.withTailText("(stack)", true);
                        }

                        lookupElementList.add(lookupElement);
                    }
                }
            }, this.visitElements);

            return lookupElementList;
        }

        @Override
        public Collection<PsiElement> getPsiTargets(StringLiteralExpression element) {

            PsiLanguageInjectionHost host = InjectedLanguageManager.getInstance(getProject()).getInjectionHost(getElement());
            if (!(host instanceof BladePsiLanguageInjectionHost)) {
                return Collections.emptyList();
            }

            final String sectionNameSource = element.getContents();
            if(StringUtils.isBlank(sectionNameSource)) {
                return Collections.emptyList();
            }

            final Set<PsiElement> uniqueSet = new HashSet<>();
            BladeTemplateUtil.visitUpPath(host.getContainingFile(), 10, parameter -> {
                if(sectionNameSource.equalsIgnoreCase(parameter.getContent())) {
                    uniqueSet.add(parameter.getPsiElement());
                }
            }, this.visitElements);

            return uniqueSet;
        }
    }

    private static class MyInjectedClassGotoCompletionProvider extends GotoCompletionProvider {
        MyInjectedClassGotoCompletionProvider(PsiElement stringLiteral) {
            super(stringLiteral);
        }

        @Override
        public Collection<LookupElement> getLookupElements() {
            return Collections.emptyList();
        }

        @Override
        public Collection<PsiElement> getPsiTargets(StringLiteralExpression element) {
            return Collections.emptyList();
        }

        @Override
        public Collection<PsiElement> getPsiTargets(PsiElement element) {
            String text = element.getText();
            List<String> strings = BladePsiUtil.extractParameters(text);
            if(strings.size() < 2) {
                return Collections.emptyList();
            }

            String contents = PsiElementUtils.trimQuote(strings.get(1));
            if(StringUtils.isBlank(contents)) {
                return Collections.emptyList();
            }

            return new ArrayList<>(PhpElementsUtil.getClassesOrInterfaces(getProject(), contents));
        }
    }

    private static class CustomDirectivesGotoCompletionProvider extends GotoCompletionProvider {
        CustomDirectivesGotoCompletionProvider(PsiElement element) {
            super(element);
        }

        @Override
        public Collection<LookupElement> getLookupElements() {

            final List<LookupElement> lookupElementList = new ArrayList<>();

            Set<String> directiveNames = CollectProjectUniqueKeys.collect(getProject(), BladeCustomDirectivesStubIndex.KEY);

            for(String directiveName: directiveNames) {
                lookupElementList.add(new BladeCustomDirectiveLookup(directiveName + "()"));
            }

            return lookupElementList;
        }

        @Override
        public Collection<PsiElement> getPsiTargets(StringLiteralExpression element) {
            return Collections.emptyList();
        }

        @Override
        public Collection<PsiElement> getPsiTargets(PsiElement psiElement) {

            Collection<PsiElement> targets = new ArrayList<>();

            String directiveName = psiElement.getText().substring(1);

            FileBasedIndex.getInstance().getFilesWithKey(
                    BladeCustomDirectivesStubIndex.KEY,
                    Collections.singleton(directiveName),
                    virtualFile -> {

                        PsiFile psiFile = PsiManager.getInstance(getProject()).findFile(virtualFile);

                        if(psiFile == null) {
                            return true;
                        }

                        psiFile.acceptChildren(new BladeCustomDirectivesVisitor(hit -> {
                            if(directiveName.equals(hit.second)) {
                                targets.add(hit.first);
                            }
                        }));

                        return true;
                    },
                    GlobalSearchScope.allScope(getProject()));

            return targets;
        }

        private class BladeCustomDirectiveLookup extends LookupElement {

            private String lookupString;

            private BladeCustomDirectiveLookup(String lookupString) {
                this.lookupString = lookupString;
            }

            @Override
            public String getLookupString() {
                return lookupString;
            }

            @Override
            public void handleInsert(InsertionContext context) {
                super.handleInsert(context);

                context.getEditor().getCaretModel().moveCaretRelatively(-1, 0, false, false, true);
            }

            public void renderElement(LookupElementPresentation presentation) {
                presentation.setItemText("@" + lookupString.substring(0, lookupString.length() - 2));
            }
        }
    }
}
