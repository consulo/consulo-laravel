package de.espend.idea.laravel.blade;

import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.ast.IElementType;
import consulo.language.util.ProcessingContext;
import com.jetbrains.php.blade.parser.BladeElementTypes;
import com.jetbrains.php.blade.psi.BladePsiDirective;
import com.jetbrains.php.blade.psi.BladePsiDirectiveParameter;
import com.jetbrains.php.blade.psi.BladeTokenTypes;
import com.jetbrains.php.lang.PhpLanguage;
import com.jetbrains.php.lang.parser.PhpElementTypes;
import com.jetbrains.php.lang.psi.elements.ArrayCreationExpression;
import com.jetbrains.php.lang.psi.elements.ParameterList;
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression;
import de.espend.idea.laravel.blade.util.BladePsiUtil;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class BladePattern {
    /**
     * Pattern for @includeIf('auth.<caret>') or @includeIf("auth.<caret>")
     * @param directives "includeIf" without "@"
     */
    public static PsiElementPattern.Capture<PsiElement> getDirectiveParameterPattern(String... directives) {
        return PlatformPatterns.psiElement().withElementType(BladeTokenTypes.DIRECTIVE_PARAMETER_CONTENT)
            .withText(PlatformPatterns.string().with(new PatternCondition<String>("Directive Quoted Content") {
                @Override
                public boolean accepts(String s, ProcessingContext processingContext) {
                    return (s.startsWith("'") || s.startsWith("\"")) && s.endsWith("'") || s.endsWith("\"");
                }
            }))
            .withParent(getDirectiveNamePattern(directives));
    }

    /**
     * Pattern for @includeIf('auth.<caret>', [])
     * @param directives "includeIf" without "@"
     */
    public static PsiElementPattern.Capture<PsiElement> getDirectiveWithAdditionalParameterPattern(String... directives) {
        return PlatformPatterns.psiElement().withElementType(BladeTokenTypes.DIRECTIVE_PARAMETER_CONTENT)
            .withText(PlatformPatterns.string().with(new PatternCondition<String>("Directive Quoted Content") {
                @Override
                public boolean accepts(String s, ProcessingContext processingContext) {
                    return s.matches("^\\s*['|\"]([^'\"]+)['|\"].*");
                }
            }))
            .withParent(getDirectiveNamePattern(directives));
    }

    /**
     * "@foobar"
     */
    private static PsiElementPattern.Capture<BladePsiDirectiveParameter> getDirectiveNamePattern(final String[] directives) {
        return PlatformPatterns.psiElement(BladePsiDirectiveParameter.class).withParent(
            PlatformPatterns.psiElement(BladePsiDirective.class).with(new PatternCondition<BladePsiDirective>("Directive Name") {
                @Override
                public boolean accepts(BladePsiDirective bladePsiDirective, ProcessingContext processingContext) {
                    for (String directive : directives) {
                        if(("@" + directive).equals(bladePsiDirective.getName())) {
                            return true;
                        }
                    }

                    return false;
                }
            })
        );
    }

    /**
     * {{ $slot }}
     * {{ $title or 'Laravel News' }}
     */
    public static PsiElementPattern.Capture<PsiElement> getTextBlockContentVariablePattern() {
        return PlatformPatterns.psiElement(BladeTokenTypes.TEXT_BLOCK_CONTENT).withParent(
            PlatformPatterns.psiElement(BladeElementTypes.TEXT_BLOCK)
        );
    }

    /**
     * "@foobar('<caret>')"
     *
     * whereas "foobar" is registered a directive
     */
    public static PsiElementPattern.Capture<PsiElement> getParameterDirectiveForElementType(IElementType... elementType) {
        return PlatformPatterns.psiElement()
            .withParent(
                PlatformPatterns.psiElement(StringLiteralExpression.class)
                    .withParent(PlatformPatterns.psiElement(ParameterList.class)).with(
                        new MyDirectiveInjectionElementPatternCondition(elementType)
                )
            )
            .withLanguage(PhpLanguage.INSTANCE);
    }

    /**
     * "@foobar(['<caret>'])"
     *
     * whereas "foobar" is registered a directive
     */
    public static PsiElementPattern.Capture<PsiElement> getArrayParameterDirectiveForElementType(IElementType... elementType) {
        return PlatformPatterns.psiElement()
            .withParent(
                PlatformPatterns.psiElement(StringLiteralExpression.class)
                    .withParent(
                        PlatformPatterns.psiElement(PhpElementTypes.ARRAY_VALUE).withParent(
                            PlatformPatterns.psiElement(ArrayCreationExpression.class)
                                .withParent(ParameterList.class)
                        )
                    )
                    .with(
                        new MyDirectiveInjectionElementPatternCondition(elementType)
                    )
            )
            .withLanguage(PhpLanguage.INSTANCE);
    }

    private static class MyDirectiveInjectionElementPatternCondition extends PatternCondition<PsiElement> {
        private final IElementType[] elementType;

        private MyDirectiveInjectionElementPatternCondition(IElementType... elementType) {
            super("Directive injection");
            this.elementType = elementType;
        }

        @Override
        public boolean accepts(PsiElement psiElement, ProcessingContext processingContext) {
            return BladePsiUtil.isDirective(psiElement, elementType);
        }
    }
}
