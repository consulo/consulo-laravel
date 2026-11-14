package de.espend.idea.laravel.routing;

import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.psi.PsiElement;
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression;
import de.espend.idea.laravel.LaravelIcons;
import de.espend.idea.laravel.LaravelProjectComponent;
import de.espend.idea.laravel.routing.utils.RoutingUtil;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionProvider;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionRegistrar;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionRegistrarParameter;
import de.espend.idea.laravel.symfony.codeInsight.utils.PhpElementsUtil;
import de.espend.idea.laravel.symfony.util.MethodMatcher;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class RoutingGotoCompletionRegistrar implements GotoCompletionRegistrar {

    private static MethodMatcher.CallToSignature[] URL_GENERATOR = new MethodMatcher.CallToSignature[] {
        new MethodMatcher.CallToSignature("\\Illuminate\\Routing\\UrlGenerator", "route"),
        new MethodMatcher.CallToSignature("\\Illuminate\\Contracts\\Routing\\UrlGenerator", "route"),
        new MethodMatcher.CallToSignature("\\Collective\\Html\\HtmlBuilder", "linkRoute"),
        new MethodMatcher.CallToSignature("\\Illuminate\\Routing\\Redirector", "route"),
        new MethodMatcher.CallToSignature("\\Laravel\\Dusk\\Browser", "visitRoute"),
        new MethodMatcher.CallToSignature("\\Laravel\\BrowserKitTesting\\Concerns\\InteractsWithPages", "visitRoute"),
    };

    @Override
    public void register(GotoCompletionRegistrarParameter registrar) {
        registrar.register(PlatformPatterns.psiElement(), psiElement -> {
            if(psiElement == null || !LaravelProjectComponent.isEnabled(psiElement)) {
                return null;
            }

            PsiElement parent = psiElement.getParent();
            if(parent != null && (
                MethodMatcher.getMatchedSignatureWithDepth(parent, URL_GENERATOR) != null ||
                PhpElementsUtil.isFunctionReference(parent, 0, "route") ||
                PhpElementsUtil.isFunctionReference(parent, 0, "link_to_route")
            )) {
                return new RouteNameGotoCompletionProvider(parent);
            }

            return null;
        });
    }

    private static class RouteNameGotoCompletionProvider extends GotoCompletionProvider {

        public RouteNameGotoCompletionProvider(PsiElement element) {
            super(element);
        }

        @Override
        public Collection<LookupElement> getLookupElements() {
            Collection<LookupElement> lookupElements = new ArrayList<>();
            for (String s : RoutingUtil.getRoutesAsNames(getElement().getProject())) {
                lookupElements.add(LookupElementBuilder.create(s).withIcon(LaravelIcons.ROUTE));
            }
            return lookupElements;
        }

        @Override
        public Collection<PsiElement> getPsiTargets(StringLiteralExpression element) {
            String contents = element.getContents();
            if(StringUtils.isBlank(contents)) {
                return Collections.emptyList();
            }

            return RoutingUtil.getRoutesAsTargets(element.getProject(), contents);
        }
    }
}
