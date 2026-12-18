package de.espend.idea.laravel.routing.utils;

import com.jetbrains.php.lang.psi.elements.ArrayCreationExpression;
import com.jetbrains.php.lang.psi.elements.ArrayHashElement;
import com.jetbrains.php.lang.psi.elements.MethodReference;
import com.jetbrains.php.lang.psi.elements.PhpExpression;
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression;
import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import de.espend.idea.laravel.symfony.codeInsight.utils.PhpElementsUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class RouteGroupUtil {
    /**
     * Analyzes Route::group elements and returns string values for specified property.
     * <pre>Route::group(['namespace' => 'Foo'], function() {
     *      Route::group(['namespace' => 'Bar'], function() {
     *          Route::get(...
     *      });
     * });</pre>
     * <p>
     * getRouteGroupPropertiesCollection(Route::get element, "namespace") will return list with 'Foo', 'Bar'
     */
    @RequiredReadAction
    public static List<String> getRouteGroupPropertiesCollection(PsiElement element, String propertyName) {
        List<String> values = new ArrayList<>();

        RouteGroupPredicate routeGroupPredicate = new RouteGroupPredicate();

        PsiElement routeGroup = PsiTreeUtil.findFirstParent(element, true, routeGroupPredicate);

        while (routeGroup != null) {
            ArrayCreationExpression arrayCreation =
                PsiTreeUtil.getChildOfType(((MethodReference) routeGroup).getParameterList(), ArrayCreationExpression.class);

            if (arrayCreation != null) {
                for (ArrayHashElement hashElement : arrayCreation.getHashElements()) {
                    if (hashElement.getKey() instanceof StringLiteralExpression keyLiteral
                        && propertyName.equals(keyLiteral.getContents())) {
                        if (hashElement.getValue() instanceof StringLiteralExpression valueLiteral) {
                            values.add(valueLiteral.getContents());
                        }
                        break;
                    }
                }
            }

            routeGroup = PsiTreeUtil.findFirstParent(routeGroup, true, routeGroupPredicate);
        }

        Collections.reverse(values);
        return values;
    }

    private static class RouteGroupPredicate implements Predicate<PsiElement> {
        private static final Set<String> AVAILABLE_CLASSES = Set.of(
            "\\Illuminate\\Routing\\Router",
            "\\Illuminate\\Support\\Facades\\Route",
            "\\Route"
        );

        @Override
        @RequiredReadAction
        public boolean test(PsiElement psiElement) {
            if (!(psiElement instanceof MethodReference methodReference)) {
                return false;
            }

            if (!"group".equals(methodReference.getName())) {
                return false;
            }

            PhpExpression classReference = methodReference.getClassReference();
            return classReference != null
                && classReference.getName() != null
                && AVAILABLE_CLASSES.contains(PhpElementsUtil.getFullClassName(methodReference, classReference.getName()));
        }
    }
}