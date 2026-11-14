package de.espend.idea.laravel.symfony.codeInsight.navigation;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.navigation.GotoDeclarationHandler;
import consulo.dataContext.DataContext;
import consulo.codeEditor.Editor;
import consulo.language.psi.PsiElement;
import consulo.localize.LocalizeValue;
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression;
import de.espend.idea.laravel.LaravelProjectComponent;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionContributor;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionProviderInterface;
import de.espend.idea.laravel.symfony.codeInsight.utils.GotoCompletionUtil;

import java.util.ArrayList;
import java.util.Collection;

@ExtensionImpl
public class GotoHandler implements GotoDeclarationHandler {
    @Override
    public PsiElement[] getGotoDeclarationTargets(PsiElement psiElement, int i, Editor editor) {

        if (!LaravelProjectComponent.isEnabled(psiElement)) {
            return PsiElement.EMPTY_ARRAY;
        }

        Collection<PsiElement> psiTargets = new ArrayList<PsiElement>();

        PsiElement parent = psiElement.getParent();

        for(GotoCompletionContributor contributor: GotoCompletionUtil.getContributors(psiElement)) {
            GotoCompletionProviderInterface gotoCompletionContributorProvider = contributor.getProvider(psiElement);
            if(gotoCompletionContributorProvider != null) {
                // @TODO: replace this: just valid PHP files
                if(parent instanceof StringLiteralExpression) {
                    psiTargets.addAll(gotoCompletionContributorProvider.getPsiTargets((StringLiteralExpression) parent));
                } else {
                    psiTargets.addAll(gotoCompletionContributorProvider.getPsiTargets(psiElement));
                }

                psiTargets.addAll(gotoCompletionContributorProvider.getPsiTargets(psiElement, i, editor));
            }
        }

        return psiTargets.toArray(new PsiElement[psiTargets.size()]);
    }

    @Override
    public LocalizeValue getActionText(DataContext dataContext) {
        return LocalizeValue.empty();
    }
}
