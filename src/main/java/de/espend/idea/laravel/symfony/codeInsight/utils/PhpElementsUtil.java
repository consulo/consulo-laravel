package de.espend.idea.laravel.symfony.codeInsight.utils;

import com.jetbrains.php.PhpIndex;
import com.jetbrains.php.codeInsight.PhpCodeInsightUtil;
import com.jetbrains.php.lang.parser.PhpElementTypes;
import com.jetbrains.php.lang.patterns.PhpPatterns;
import com.jetbrains.php.lang.psi.PhpPsiUtil;
import com.jetbrains.php.lang.psi.elements.*;
import consulo.annotation.access.RequiredReadAction;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import de.espend.idea.laravel.symfony.dic.MethodReferenceBag;
import de.espend.idea.laravel.symfony.util.ParameterBag;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PhpElementsUtil {
    static public @Nullable PhpClass getClassInterface(Project project, String className) {
        // api workaround for at least interfaces
        if(!className.startsWith("\\")) {
            className = "\\" + className;
        }

        Collection<PhpClass> phpClasses = PhpIndex.getInstance(project).getAnyByFQN(className);
        return phpClasses.size() == 0 ? null : phpClasses.iterator().next();
    }

    static public @Nullable Method getClassMethod(Project project, String phpClassName, String methodName) {
        // we need here an each; because eg Command is non unique because phar file
        for(PhpClass phpClass: PhpIndex.getInstance(project).getClassesByFQN(phpClassName)) {
            Method method = getClassMethod(phpClass, methodName);
            if(method != null) {
                return method;
            }
        }

        return null;
    }

    static public @Nullable Method getClassMethod(PhpClass phpClass, String methodName) {
        for(Method method: phpClass.getMethods()) {
            if(method.getName().equals(methodName)) {
                return method;
            }
        }
        return null;
    }

    static public Collection<PhpClass> getClassesOrInterfaces(Project project, String className) {
        // api workaround for at least interfaces
        if(!className.startsWith("\\")) {
            className = "\\" + className;
        }

        return PhpIndex.getInstance(project).getAnyByFQN(className);
    }

    public static @Nullable MethodReferenceBag getMethodParameterReferenceBag(PsiElement psiElement) {
        return getMethodParameterReferenceBag(psiElement, -1);
    }

    public static @Nullable MethodReferenceBag getMethodParameterReferenceBag(PsiElement psiElement, int wantIndex) {
        PsiElement variableContext = psiElement.getContext();
        if(!(variableContext instanceof ParameterList)) {
            return null;
        }

        ParameterList parameterList = (ParameterList) variableContext;
        if (!(parameterList.getContext() instanceof MethodReference)) {
            return null;
        }

        ParameterBag currentIndex = getCurrentParameterIndex(psiElement);
        if(currentIndex == null) {
            return null;
        }

        if(wantIndex >= 0 && currentIndex.getIndex() != wantIndex) {
            return null;
        }

        return new MethodReferenceBag(parameterList, (MethodReference) parameterList.getContext(), currentIndex);
    }

    public static boolean isFunctionReference(PsiElement psiElement, int wantIndex, String... funcName) {
        if(!(psiElement.getContext() instanceof ParameterList parameterList)) {
            return false;
        }

        if (!(parameterList.getContext() instanceof FunctionReference functionRef)) {
            return false;
        }

        String name = functionRef.getName();

        if(name == null || !Arrays.asList(funcName).contains(name)) {
            return false;
        }

        ParameterBag currentIndex = getCurrentParameterIndex(psiElement);
        if(currentIndex == null) {
            return false;
        }

        return !(wantIndex >= 0 && currentIndex.getIndex() != wantIndex);
    }

    public static @Nullable ParameterBag getCurrentParameterIndex(PsiElement psiElement) {
        if (!(psiElement.getContext() instanceof ParameterList parameterList)) {
            return null;
        }

        if (!(parameterList.getContext() instanceof ParameterListOwner)) {
            return null;
        }

        return getCurrentParameterIndex(parameterList.getParameters(), psiElement);
    }

    public static @Nullable ParameterBag getCurrentParameterIndex(PsiElement[] parameters, PsiElement parameter) {
        int i;
        for(i = 0; i < parameters.length; i = i + 1) {
            if(parameters[i].equals(parameter)) {
                return new ParameterBag(i, parameters[i]);
            }
        }

        return null;
    }

    @RequiredReadAction
    public static PsiElement @Nullable [] getMethodParameterReferences(Method method, int parameterIndex) {
        // we dont have a parameter on resolved method
        Parameter[] parameters = method.getParameters();
        if(parameters.length == 0 || parameterIndex >= parameters.length) {
            return null;
        }

        final String tempVariableName = parameters[parameterIndex].getName();
        return PsiTreeUtil.collectElements(
            method.getLastChild(),
            element -> element instanceof Variable variable && tempVariableName.equals(variable.getName())
        );
    }

    @RequiredReadAction
    public static @Nullable ArrayCreationExpression getCompletableArrayCreationElement(PsiElement psiElement) {
        // array('<test>' => '')
        if(PhpPatterns.psiElement(PhpElementTypes.ARRAY_KEY).accepts(psiElement.getContext())) {
            PsiElement arrayKey = psiElement.getContext();
            if (arrayKey != null && arrayKey.getContext() instanceof ArrayHashElement arrayHashElement
                && arrayHashElement.getContext() instanceof ArrayCreationExpression arrayCreationExpression) {
                return arrayCreationExpression;
            }
        }

        // on array creation key dont have value, so provide completion here also
        // array('foo' => 'bar', '<test>')
        if(PhpPatterns.psiElement(PhpElementTypes.ARRAY_VALUE).accepts(psiElement.getContext())) {
            PsiElement arrayKey = psiElement.getContext();
            if (arrayKey != null && arrayKey.getContext() instanceof ArrayCreationExpression arrayCreationExpression) {
                return arrayCreationExpression;
            }
        }

        return null;
    }

    @RequiredReadAction
    public static @Nullable String getStringValue(@Nullable PsiElement psiElement) {
        return getStringValue(psiElement, 0);
    }

    @RequiredReadAction
    private static @Nullable String getStringValue(@Nullable PsiElement psiElement, int depth) {
        if(psiElement == null || ++depth > 5) {
            return null;
        }

        if(psiElement instanceof StringLiteralExpression literal) {
            String resolvedString = literal.getContents();
            if(StringUtils.isEmpty(resolvedString)) {
                return null;
            }

            return resolvedString;
        }

        if(psiElement instanceof Field field) {
            return getStringValue(field.getDefaultValue(), depth);
        }

        if(psiElement instanceof PhpReference) {
            PsiReference psiReference = psiElement.getReference();
            if(psiReference == null) {
                return null;
            }

            PsiElement ref = psiReference.resolve();
            if (ref instanceof PhpReference || ref instanceof Field) {
                return getStringValue(ref, depth);
            }
        }

        return null;
    }

    static public @Nullable PhpPsiElement getArrayValue(ArrayCreationExpression arrayCreationExpression, String name) {
        for(ArrayHashElement arrayHashElement: arrayCreationExpression.getHashElements()) {
            PhpPsiElement child = arrayHashElement.getKey();
            if (child instanceof StringLiteralExpression literal && literal.getContents().equals(name)) {
                return arrayHashElement.getValue();
            }
        }

        return null;
    }

    static public @Nullable String getArrayValueString(ArrayCreationExpression arrayCreationExpression, String name) {
        PhpPsiElement phpPsiElement = getArrayValue(arrayCreationExpression, name);
        if(phpPsiElement == null) {
            return null;
        }

        if(phpPsiElement instanceof StringLiteralExpression literal) {
            return literal.getContents();
        }

        return null;
    }

    /**
     * Gets array key-value as single PsiElement map
     *
     * ['foo' => $bar]
     */
    static public Map<String, PsiElement> getArrayValueMap(ArrayCreationExpression arrayCreationExpression) {
        Map<String, PsiElement> keys = new HashMap<>();

        for(ArrayHashElement arrayHashElement: arrayCreationExpression.getHashElements()) {
            if(arrayHashElement.getKey() instanceof StringLiteralExpression literal) {
                PhpPsiElement value = arrayHashElement.getValue();
                if(value != null) {
                    keys.put(literal.getContents(), value);
                }
            }
        }

        return keys;
    }


    /**
     * Gets string values of array
     *
     * ["value", "value2"]
     */
    @RequiredReadAction
    static public Set<String> getArrayValuesAsString(ArrayCreationExpression arrayCreationExpression) {
        return getArrayValuesAsMap(arrayCreationExpression).keySet();
    }

    /**
     * Get array string values mapped with their PsiElements
     *
     * ["value", "value2"]
     */
    @RequiredReadAction
    static public Map<String, PsiElement> getArrayValuesAsMap(ArrayCreationExpression arrayCreationExpression) {
        List<PsiElement> arrayValues = PhpPsiUtil.getChildren(
            arrayCreationExpression,
            psiElement -> psiElement.getNode().getElementType() == PhpElementTypes.ARRAY_VALUE
        );

        Map<String, PsiElement> keys = new HashMap<>();
        for (PsiElement child : arrayValues) {
            String stringValue = PhpElementsUtil.getStringValue(child.getFirstChild());
            if(StringUtils.isNotBlank(stringValue)) {
                keys.put(stringValue, child);
            }
        }

        return keys;
    }

    /**
     * $this->methodName('service_name')
     * $this->methodName(SERVICE::NAME)
     * $this->methodName($this->name)
     */
    @RequiredReadAction
    static public boolean isMethodWithFirstStringOrFieldReference(PsiElement psiElement, String... methodName) {
        if(!PlatformPatterns
            .psiElement(PhpElementTypes.METHOD_REFERENCE)
            .withChild(PlatformPatterns
                    .psiElement(PhpElementTypes.PARAMETER_LIST)
                    .withFirstChild(PlatformPatterns.or(
                        PlatformPatterns.psiElement(PhpElementTypes.STRING),
                        PlatformPatterns.psiElement(PhpElementTypes.FIELD_REFERENCE),
                        PlatformPatterns.psiElement(PhpElementTypes.CLASS_CONSTANT_REFERENCE)
                    ))
            ).accepts(psiElement)) {

            return false;
        }

        // cant we move it up to PlatformPatterns? withName condition dont looks working
        String methodRefName = ((MethodReference) psiElement).getName();

        return null != methodRefName && Arrays.asList(methodName).contains(methodRefName);
    }

    @RequiredReadAction
    public static Map<String, String> getUseImports(PsiElement element) {
        // search for use alias in local file
        final Map<String, String> useImports = new HashMap<>();

        PhpPsiElement scope = PhpCodeInsightUtil.findScopeForUseOperator(element);
        if(scope == null) {
            return useImports;
        }

        for (PhpUseList phpUseList : PhpCodeInsightUtil.collectImports(scope)) {
            for (PhpUse phpUse : phpUseList.getDeclarations()) {
                String alias = phpUse.getAliasName();
                if (alias != null) {
                    useImports.put(alias, phpUse.getFQN());
                } else {
                    useImports.put(phpUse.getName(), phpUse.getFQN());
                }
            }
        }

        return useImports;
    }

    /**
     * Returns full classname for given element. Example:  use \Illuminate\Support\Facades\Route;
     * For 'Route::group(...' method reference getFullClassName(groupPsiElement, 'Route') will return '\Illuminate\Support\Facades\Route'
     *
     * @param element Psi element to search imports for
     * @param className base class name
     * @return Canonized full class name
     */
    @RequiredReadAction
    public static String getFullClassName(PsiElement element, String className) {
        Map<String, String> useImports = PhpElementsUtil.getUseImports(element);

        String fullClassName = useImports.getOrDefault(className, className);

        if(!fullClassName.startsWith("\\")) {
            return "\\" + fullClassName;
        }

        return fullClassName;
    }

    /**
     * Foobar::class => "Foobar"
     */
    @RequiredReadAction
    public static @Nullable String getClassConstantFqn(MemberReference value) {
        if(value.getClassReference() instanceof PhpReference ref) {
            String fqn = ref.getFQN();
            if(StringUtils.isNotBlank(fqn)) {
                return StringUtils.stripStart(fqn, "\\");
            }
        }

        return null;
    }
}
