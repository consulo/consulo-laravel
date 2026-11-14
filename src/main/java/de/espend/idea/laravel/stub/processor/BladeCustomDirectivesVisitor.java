package de.espend.idea.laravel.stub.processor;

import consulo.util.lang.Pair;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiRecursiveElementVisitor;
import com.jetbrains.php.lang.psi.elements.MethodReference;
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression;
import de.espend.idea.laravel.symfony.codeInsight.utils.PhpElementsUtil;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class BladeCustomDirectivesVisitor extends PsiRecursiveElementVisitor {
    private static Set<String> availableClasses = new HashSet<>(
        Arrays.asList("\\Illuminate\\Support\\Facades\\Blade", "\\Blade")
    );

    private Consumer<Pair<PsiElement, String>> consumer;

    public BladeCustomDirectivesVisitor(Consumer<Pair<PsiElement, String>> consumer) {
        this.consumer = consumer;
    }

    @Override
    public void visitElement(PsiElement element) {

        if (element instanceof MethodReference) {
            visitMethodReference((MethodReference) element);
        }

        super.visitElement(element);
    }

    private void visitMethodReference(MethodReference methodReference) {

        if (!"directive".equals(methodReference.getName())) {
            return;
        }

        PsiElement[] parameters = methodReference.getParameters();

        if (parameters.length == 0) {
            return;
        }

        if (!(parameters[0] instanceof StringLiteralExpression)) {
            return;
        }

        checkClassName(methodReference, ((StringLiteralExpression) parameters[0]).getContents());
    }

    private void checkClassName(MethodReference methodReference, String directiveName) {

        if(methodReference.getClassReference() == null || methodReference.getClassReference().getText() == null) {
            return;
        }

        if(availableClasses.contains(PhpElementsUtil.getFullClassName(methodReference, methodReference.getClassReference().getText()))) {
            consumer.accept(Pair.create(methodReference, directiveName));
        }
    }
}