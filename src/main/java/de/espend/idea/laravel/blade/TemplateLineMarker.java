package de.espend.idea.laravel.blade;

import consulo.language.editor.gutter.LineMarkerInfo;
import consulo.language.editor.gutter.LineMarkerProvider;
import consulo.language.editor.ui.navigation.NavigationGutterIconBuilder;
import consulo.language.navigation.GotoRelatedItem;
import consulo.codeEditor.markup.GutterIconRenderer;
import consulo.project.Project;
import consulo.application.util.NotNullLazyValue;
import consulo.util.lang.Pair;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.LeafPsiElement;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.index.io.ID;
import com.jetbrains.php.PhpIcons;
import com.jetbrains.php.blade.BladeFileType;
import com.jetbrains.php.blade.BladeLanguage;
import com.jetbrains.php.blade.psi.BladePsiDirectiveParameter;
import com.jetbrains.php.blade.psi.BladeTokenTypes;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.Pass;
import consulo.ui.image.Image;
import de.espend.idea.laravel.LaravelIcons;
import de.espend.idea.laravel.LaravelProjectComponent;
import de.espend.idea.laravel.blade.util.BladePsiUtil;
import de.espend.idea.laravel.blade.util.BladeTemplateUtil;
import de.espend.idea.laravel.stub.*;
import de.espend.idea.laravel.util.PsiElementUtils;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
@ExtensionImpl
public class TemplateLineMarker implements LineMarkerProvider {
    @Nullable
    @Override
    public LineMarkerInfo getLineMarkerInfo(PsiElement psiElement) {
        return null;
    }

    @Override
    public Language getLanguage() {
        return BladeLanguage.INSTANCE;
    }

    @Override
    public void collectSlowLineMarkers(List<PsiElement> psiElements, Collection<LineMarkerInfo> lineMarkers) {
        // we need project element; so get it from first item
        if(psiElements.size() == 0) {
            return;
        }

        Project project = psiElements.get(0).getProject();
        if(!LaravelProjectComponent.isEnabled(project)) {
            return;
        }

        LazyVirtualFileTemplateResolver resolver = null;

        for(PsiElement psiElement: psiElements) {
            if(psiElement instanceof PsiFile) {
                // template file like rendering: like "extends" path

                if (resolver == null) {
                    resolver = new LazyVirtualFileTemplateResolver();
                }

                lineMarkers.addAll(collectTemplateFileRelatedFiles((PsiFile) psiElement, resolver));
            } else if(psiElement instanceof LeafPsiElement) {

                if (psiElement.getNode().getElementType() == BladeTokenTypes.SECTION_DIRECTIVE) {
                    // @section()

                    Pair<BladePsiDirectiveParameter, String> section = extractSectionParameter(psiElement);
                    if(section != null) {
                        if(resolver == null) {
                            resolver = new LazyVirtualFileTemplateResolver();
                        }

                        lineMarkers.addAll(collectOverwrittenSection((LeafPsiElement) psiElement, section.getSecond(), resolver));
                        lineMarkers.addAll(collectImplementsSection((LeafPsiElement) psiElement, section.getSecond(), resolver));
                    }
                } else if(psiElement.getNode().getElementType() == BladeTokenTypes.YIELD_DIRECTIVE) {
                    // @yield()

                    Pair<BladePsiDirectiveParameter, String> section = extractSectionParameter(psiElement);
                    if(section != null) {
                        if(resolver == null) {
                            resolver = new LazyVirtualFileTemplateResolver();
                        }

                        lineMarkers.addAll(collectImplementsSection((LeafPsiElement) psiElement, section.getSecond(), resolver));
                    }
                } else if(psiElement.getNode().getElementType() == BladeTokenTypes.STACK_DIRECTIVE) {
                    // @stack()

                    Pair<BladePsiDirectiveParameter, String> section = extractSectionParameter(psiElement);
                    if(section != null) {
                        if(resolver == null) {
                            resolver = new LazyVirtualFileTemplateResolver();
                        }

                        lineMarkers.addAll(collectStackImplements((LeafPsiElement) psiElement, section.getSecond(), resolver));
                    }
                } else if(psiElement.getNode().getElementType() == BladeTokenTypes.PUSH_DIRECTIVE) {
                    // @push('scripts')

                    Pair<BladePsiDirectiveParameter, String> section = extractSectionParameter(psiElement);
                    if(section != null) {
                        if(resolver == null) {
                            resolver = new LazyVirtualFileTemplateResolver();
                        }

                        lineMarkers.addAll(collectPushOverwrites((LeafPsiElement) psiElement, section.getSecond()));
                    }
                } else if(psiElement.getNode().getElementType() == BladeTokenTypes.SLOT_DIRECTIVE) {
                    // @slot('foobar')

                    Pair<BladePsiDirectiveParameter, String> section = extractSectionParameter(psiElement);
                    if (section != null) {
                        if (resolver == null) {
                            resolver = new LazyVirtualFileTemplateResolver();
                        }

                        lineMarkers.addAll(collectSlotOverwrites((LeafPsiElement) psiElement, section.getFirst(), section.getSecond(), resolver));
                    }
                }
            }
        }
    }

    /**
     * Extract parameter: @foobar('my_value')
     */
    @Nullable
    private Pair<BladePsiDirectiveParameter, String> extractSectionParameter(PsiElement psiElement) {
        PsiElement nextSibling = psiElement.getNextSibling();

        if(nextSibling instanceof BladePsiDirectiveParameter) {
            String sectionName = BladePsiUtil.getSection(nextSibling);
            if (sectionName != null && StringUtils.isNotBlank(sectionName)) {
                return Pair.create((BladePsiDirectiveParameter) nextSibling, sectionName);
            }
        }

        return null;
    }

    /**
     * Like this @section('sidebar')
     */
    private Collection<LineMarkerInfo<?>> collectOverwrittenSection(LeafPsiElement psiElement, String sectionName, LazyVirtualFileTemplateResolver resolver) {
        List<GotoRelatedItem> gotoRelatedItems = new ArrayList<>();

        for(PsiElement psiElement1 : psiElement.getContainingFile().getChildren()) {
            PsiElement extendDirective = psiElement1.getFirstChild();
            if(extendDirective != null && extendDirective.getNode().getElementType() == BladeTokenTypes.EXTENDS_DIRECTIVE) {
                PsiElement bladeParameter = extendDirective.getNextSibling();
                if(bladeParameter instanceof BladePsiDirectiveParameter) {
                    String extendTemplate = BladePsiUtil.getSection(bladeParameter);
                    if(extendTemplate != null) {
                        for(VirtualFile virtualFile: resolver.resolveTemplateName(psiElement.getProject(), extendTemplate)) {
                            PsiFile psiFile = PsiManager.getInstance(psiElement.getProject()).findFile(virtualFile);
                            if(psiFile != null) {
                                visitOverwrittenTemplateFile(psiFile, gotoRelatedItems, sectionName, resolver);
                            }
                        }
                    }
                }
            }
        }

        if(gotoRelatedItems.size() == 0) {
            return Collections.emptyList();
        }

        return Collections.singletonList(
            getRelatedPopover("Parent Section", "Blade Section", psiElement, gotoRelatedItems, PhpIcons.OVERRIDES, "Show parent section")
        );
    }

    private Collection<LineMarkerInfo<?>> collectTemplateFileRelatedFiles(PsiFile psiFile, LazyVirtualFileTemplateResolver resolver) {
        Collection<String> collectedTemplates = resolver.resolveTemplateName(psiFile);
        if(collectedTemplates.size() == 0) {
            return Collections.emptyList();
        }

        // lowercase for index
        Set<String> templateNames = new HashSet<>();
        for (String templateName : collectedTemplates) {
            templateNames.add(templateName);
            templateNames.add(templateName.toLowerCase());
        }

        // normalize all template names and support both: "foo.bar" and "foo/bar"
        templateNames.addAll(new HashSet<>(templateNames)
            .stream().map(templateName -> templateName.replace(".", "/"))
            .collect(Collectors.toList())
        );

        AtomicBoolean includeLineMarker = new AtomicBoolean(false);
        for(ID<String, Void> key : Arrays.asList(BladeExtendsStubIndex.KEY, BladeSectionStubIndex.KEY, BladeIncludeStubIndex.KEY, BladeEachStubIndex.KEY)) {
            for(String templateName: templateNames) {
                FileBasedIndex.getInstance().getFilesWithKey(key, Collections.singleton(templateName), virtualFile -> {
                    includeLineMarker.set(true);

                    // stop on first file match
                    return false;
                }, GlobalSearchScope.getScopeRestrictedByFileTypes(GlobalSearchScope.allScope(psiFile.getProject()), BladeFileType.INSTANCE));
            }

            // found an element; stop iteration for all index keys
            if(includeLineMarker.get()) {
                break;
            }
        }

        Collection<LineMarkerInfo<?>> lineMarkers = new ArrayList<>();

        if(includeLineMarker.get()) {
            NavigationGutterIconBuilder<PsiElement> builder = NavigationGutterIconBuilder
                .create(PhpIcons.IMPLEMENTED)
                .setTargets(new TemplateIncludeCollectionNotNullLazyValue(psiFile.getProject(), templateNames))
                .setTooltipText("Navigate to Blade file");

            lineMarkers.add(builder.createLineMarkerInfo(psiFile));
        }

        // try to find at least von controller target; lazyly load target later via click
        boolean controllerLineMarker = false;
        for(String templateName: templateNames) {
            Collection<VirtualFile> files = FileBasedIndex.getInstance().getContainingFiles(PhpTemplateUsageStubIndex.KEY, templateName, GlobalSearchScope.allScope(psiFile.getProject()));
            if(files.size() > 0) {
                controllerLineMarker = true;
                break;
            }
        }

        if(controllerLineMarker) {
            NavigationGutterIconBuilder<PsiElement> builder = NavigationGutterIconBuilder
                .create(LaravelIcons.TEMPLATE_CONTROLLER_LINE_MARKER)
                .setTargets(new ControllerRenderViewCollectionNotNullLazyValue(psiFile.getProject(), templateNames))
                .setTooltipText("Navigate to controller");

            lineMarkers.add(builder.createLineMarkerInfo(psiFile));
        }

        return lineMarkers;
    }

    private LineMarkerInfo getRelatedPopover(String singleItemTitle, String singleItemTooltipPrefix, PsiElement lineMarkerTarget, Collection<GotoRelatedItem> gotoRelatedItems, Image icon, String accessibleName) {
        // single item has no popup
        String title = singleItemTitle;
        if(gotoRelatedItems.size() == 1) {
            String customName = gotoRelatedItems.iterator().next().getCustomName();
            if(customName != null) {
                title = String.format(singleItemTooltipPrefix, customName);
            }
        }

        String tooltip = title;
        return new LineMarkerInfo<>(
            lineMarkerTarget,
            lineMarkerTarget.getTextRange(),
            icon,
            Pass.LINE_MARKERS,
            element -> tooltip,
            new RelatedPopupGotoLineMarker.NavigationHandler(gotoRelatedItems),
            GutterIconRenderer.Alignment.RIGHT
        );
    }

    private void visitOverwrittenTemplateFile(PsiFile psiFile, List<GotoRelatedItem> gotoRelatedItems, String sectionName, LazyVirtualFileTemplateResolver resolver) {
        visitOverwrittenTemplateFile(psiFile, gotoRelatedItems, sectionName, 10, resolver);
    }

    private void visitOverwrittenTemplateFile(PsiFile psiFile, List<GotoRelatedItem> gotoRelatedItems, String sectionName, int depth, LazyVirtualFileTemplateResolver resolver) {
        // simple secure recursive calls
        if(depth-- <= 0) {
            return;
        }

        BladeTemplateUtil.DirectiveParameterVisitor visitor = parameter -> {
            if (sectionName.equalsIgnoreCase(parameter.getContent())) {
                gotoRelatedItems.add(new RelatedPopupGotoLineMarker.PopupGotoRelatedItem(parameter.getPsiElement()).withIcon(LaravelIcons.LARAVEL, LaravelIcons.LARAVEL));
            }
        };

        BladeTemplateUtil.visitSection(psiFile, visitor);
        BladeTemplateUtil.visitYield(psiFile, visitor);

        final int finalDepth = depth;
        BladeTemplateUtil.visitExtends(psiFile, parameter -> {
            for (VirtualFile virtualFile : resolver.resolveTemplateName(psiFile.getProject(), parameter.getContent())) {
                PsiFile templatePsiFile = PsiManager.getInstance(psiFile.getProject()).findFile(virtualFile);
                if (templatePsiFile != null) {
                    visitOverwrittenTemplateFile(templatePsiFile, gotoRelatedItems, sectionName, finalDepth, resolver);
                }
            }
        });

    }

    /**
     * Find all sub implementations of a section that are overwritten by an extends tag
     * Possible targets are: @section('sidebar')
     */
    private Collection<LineMarkerInfo<?>> collectImplementsSection(LeafPsiElement psiElement, String sectionName, LazyVirtualFileTemplateResolver resolver) {
        Collection<String> templateNames = resolver.resolveTemplateName(psiElement.getContainingFile());
        if(templateNames.size() == 0) {
            return Collections.emptyList();
        }

        Collection<GotoRelatedItem> gotoRelatedItems = new ArrayList<>();

        Set<VirtualFile> virtualFiles = BladeTemplateUtil.getExtendsImplementations(psiElement.getProject(), templateNames);
        if(virtualFiles.size() == 0) {
            return Collections.emptyList();
        }

        for(VirtualFile virtualFile: virtualFiles) {
            PsiFile psiFile = PsiManager.getInstance(psiElement.getProject()).findFile(virtualFile);
            if(psiFile != null) {
                BladeTemplateUtil.visitSection(psiFile, parameter -> {
                    if (sectionName.equalsIgnoreCase(parameter.getContent())) {
                        gotoRelatedItems.add(new RelatedPopupGotoLineMarker.PopupGotoRelatedItem(parameter.getPsiElement()).withIcon(LaravelIcons.LARAVEL, LaravelIcons.LARAVEL));
                    }
                });
            }
        }

        if(gotoRelatedItems.size() == 0) {
            return Collections.emptyList();
        }

        return Collections.singletonList(
            getRelatedPopover("Template", "Blade File", psiElement, gotoRelatedItems, PhpIcons.IMPLEMENTED, "Show template")
        );
    }

    /**
     * Support: @stack('foobar')
     */
    private Collection<LineMarkerInfo<?>> collectStackImplements(LeafPsiElement psiElement, String sectionName, LazyVirtualFileTemplateResolver resolver) {
        Collection<String> templateNames = resolver.resolveTemplateName(psiElement.getContainingFile());
        if(templateNames.size() == 0) {
            return Collections.emptyList();
        }

        List<GotoRelatedItem> gotoRelatedItems = new ArrayList<>();

        Set<VirtualFile> virtualFiles = BladeTemplateUtil.getExtendsImplementations(psiElement.getProject(), templateNames);
        if(virtualFiles.size() == 0) {
            return Collections.emptyList();
        }

        for(VirtualFile virtualFile: virtualFiles) {
            PsiFile psiFile = PsiManager.getInstance(psiElement.getProject()).findFile(virtualFile);
            if(psiFile != null) {
                BladeTemplateUtil.visit(psiFile, BladeTokenTypes.PUSH_DIRECTIVE, parameter -> {
                    if (sectionName.equalsIgnoreCase(parameter.getContent())) {
                        gotoRelatedItems.add(new RelatedPopupGotoLineMarker.PopupGotoRelatedItem(parameter.getPsiElement()).withIcon(LaravelIcons.LARAVEL, LaravelIcons.LARAVEL));
                    }
                });
            }
        }

        if(gotoRelatedItems.size() == 0) {
            return Collections.emptyList();
        }

        return Collections.singletonList(
            getRelatedPopover("Push Implementation", "Push Implementation", psiElement, gotoRelatedItems, PhpIcons.IMPLEMENTED, "Go to push Implementation")
        );
    }

    /**
     * Support: @push('foobar')
     */
    private Collection<LineMarkerInfo<?>> collectPushOverwrites(LeafPsiElement psiElement, String sectionName) {
        final List<GotoRelatedItem> gotoRelatedItems = new ArrayList<>();

        BladeTemplateUtil.visitUpPath(psiElement.getContainingFile(), 10, parameter -> {
            if(sectionName.equalsIgnoreCase(parameter.getContent())) {
                gotoRelatedItems.add(new RelatedPopupGotoLineMarker.PopupGotoRelatedItem(parameter.getPsiElement()).withIcon(LaravelIcons.LARAVEL, LaravelIcons.LARAVEL));
            }
        }, BladeTokenTypes.STACK_DIRECTIVE);

        if(gotoRelatedItems.size() == 0) {
            return Collections.emptyList();
        }

        return Collections.singletonList(
            getRelatedPopover("Stack Section", "Stack Overwrites", psiElement, gotoRelatedItems, PhpIcons.OVERRIDES, "Go to stack section")
        );
    }

    /**
     * Support: @slot('foobar')
     */
    private Collection<LineMarkerInfo<?>> collectSlotOverwrites(LeafPsiElement psiElement, BladePsiDirectiveParameter parameter, String sectionName, LazyVirtualFileTemplateResolver resolver) {
        String component = BladePsiUtil.findComponentForSlotScope(parameter);
        if(component == null) {
            return Collections.emptyList();
        }

        List<GotoRelatedItem> gotoRelatedItems = new ArrayList<>();

        for (VirtualFile virtualFile : resolver.resolveTemplateName(psiElement.getProject(), component)) {
            PsiFile file = PsiManager.getInstance(psiElement.getProject()).findFile(virtualFile);
            if(file == null) {
                continue;
            }

            gotoRelatedItems.addAll(BladePsiUtil.collectPrintBlockVariableTargets(file, sectionName).stream()
                .map((Function<PsiElement, GotoRelatedItem>) element ->
                    new RelatedPopupGotoLineMarker.PopupGotoRelatedItem(element).withIcon(LaravelIcons.LARAVEL, LaravelIcons.LARAVEL))
                .collect(Collectors.toList()
            ));
        }

        if(gotoRelatedItems.size() == 0) {
            return Collections.emptyList();
        }

        return Collections.singletonList(
            getRelatedPopover("Slot Overwrites", "Slot Overwrites", psiElement, gotoRelatedItems, PhpIcons.OVERRIDES, "Go to slot")
        );
    }

    /**
     * Provide navigation for all rendering calls in php controller of given template names
     */
    private static class ControllerRenderViewCollectionNotNullLazyValue extends NotNullLazyValue<Collection<? extends PsiElement>> {
        private final Project project;

        private final Collection<String> templateNames;

        private ControllerRenderViewCollectionNotNullLazyValue(Project project, Collection<String> templateNames) {
            this.project = project;
            this.templateNames = templateNames;
        }

        @Override
        protected Collection<? extends PsiElement> compute() {
            Collection<VirtualFile> files = new HashSet<>();

            // find template usages of controller
            for (String templateName: templateNames) {
                files.addAll(FileBasedIndex.getInstance().getContainingFiles(
                    PhpTemplateUsageStubIndex.KEY,
                    templateName,
                    GlobalSearchScope.allScope(project)
                ));
            }

            Collection<PsiElement> targets = new ArrayList<>();

            for (PsiFile psiFile : PsiElementUtils.convertVirtualFilesToPsiFiles(project, files)) {
                Collection<Pair<String, PsiElement>> pairs = BladeTemplateUtil.getViewTemplatesPairScope(psiFile);

                for (String templateName : templateNames) {
                    for (Pair<String, PsiElement> pair : pairs) {
                        if (templateName.equalsIgnoreCase(pair.first)) {
                            targets.add(pair.getSecond());
                        }
                    }
                }
            }

            return targets;
        }
    }

    /**
     * Provide navigation for all rendering calls in php controller of given template names
     */
    private static class TemplateIncludeCollectionNotNullLazyValue extends NotNullLazyValue<Collection<? extends PsiElement>> {
        private final Project project;

        private final Collection<String> templateNames;

        private TemplateIncludeCollectionNotNullLazyValue(Project project, Collection<String> templateNames) {
            this.project = project;
            this.templateNames = templateNames;
        }

        @Override
        protected Collection<? extends PsiElement> compute() {
            Collection<VirtualFile> virtualFiles = new ArrayList<>();

            for(ID<String, Void> key : Arrays.asList(BladeExtendsStubIndex.KEY, BladeSectionStubIndex.KEY, BladeIncludeStubIndex.KEY, BladeEachStubIndex.KEY)) {
                for(String templateName: templateNames) {
                    FileBasedIndex.getInstance().getFilesWithKey(key, Collections.singleton(templateName), virtualFile -> {
                        virtualFiles.add(virtualFile);
                        return true;
                    }, GlobalSearchScope.getScopeRestrictedByFileTypes(GlobalSearchScope.allScope(project), BladeFileType.INSTANCE));
                }
            }

            return PsiElementUtils.convertVirtualFilesToPsiFiles(project, virtualFiles);
        }
    }
}
