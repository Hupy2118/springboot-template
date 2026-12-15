package com.cmbchina.template.core.v3;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Immutable V3 Runtime Source snapshot. */
public final class CodeTemplateRelease {
    private final String revision;
    private final Map<String, byte[]> frontendAgents;
    private final Map<String, byte[]> backendAgents;
    private final Map<String, byte[]> contracts;
    private final Map<String, byte[]> frontendBase;
    private final Map<String, byte[]> frontendOnlyOverlay;
    private final Map<String, byte[]> backendBase;
    private final Map<String, ExtensionRelease> extensions;

    /** 保存模板根目录契约与双端源码的不可变快照。 */
    public CodeTemplateRelease(String revision, Map<String, byte[]> contracts, Map<String, byte[]> frontendBase, Map<String, byte[]> backendBase,
                               Map<String, ExtensionRelease> extensions) {
        this(revision, contracts, frontendBase, backendBase, extensions,
                Collections.<String, byte[]>emptyMap(), Collections.<String, byte[]>emptyMap(),
                Collections.<String, byte[]>emptyMap());
    }
    public CodeTemplateRelease(String revision, Map<String, byte[]> contracts, Map<String, byte[]> frontendBase,
            Map<String, byte[]> backendBase, Map<String, ExtensionRelease> extensions,
            Map<String, byte[]> frontendAgents, Map<String, byte[]> backendAgents) {
        this(revision, contracts, frontendBase, backendBase, extensions, frontendAgents, backendAgents,
                Collections.<String, byte[]>emptyMap());
    }
    public CodeTemplateRelease(String revision, Map<String, byte[]> contracts, Map<String, byte[]> frontendBase,
            Map<String, byte[]> backendBase, Map<String, ExtensionRelease> extensions,
            Map<String, byte[]> frontendAgents, Map<String, byte[]> backendAgents,
            Map<String, byte[]> frontendOnlyOverlay) {
        this.frontendAgents = copyBytes(frontendAgents);
        this.backendAgents = copyBytes(backendAgents);
        this.revision = revision;
        this.contracts = copyBytes(contracts);
        this.frontendBase = copyBytes(frontendBase);
        this.frontendOnlyOverlay = copyBytes(frontendOnlyOverlay);
        this.backendBase = copyBytes(backendBase);
        this.extensions = Collections.unmodifiableMap(new LinkedHashMap<String, ExtensionRelease>(extensions));
    }
    private static Map<String, byte[]> copyBytes(Map<String, byte[]> source) {
        Map<String, byte[]> result = new LinkedHashMap<String, byte[]>();
        for (Map.Entry<String, byte[]> entry : source.entrySet()) result.put(entry.getKey(), entry.getValue().clone());
        return Collections.unmodifiableMap(result);
    }
    /** 返回随生成工程交付的路由契约文件。 */
    public Map<String, byte[]> contracts() { return copyBytes(contracts); }
    public Map<String, byte[]> frontendAgents() { return copyBytes(frontendAgents); }
    public Map<String, byte[]> backendAgents() { return copyBytes(backendAgents); }
    public String revision() { return revision; }
    public Map<String, byte[]> frontendBase() { return copyBytes(frontendBase); }
    /** 返回纯前端模式下覆盖 frontend/base 的适配文件集合。 */
    public Map<String, byte[]> frontendOnlyOverlay() { return copyBytes(frontendOnlyOverlay); }
    public Map<String, byte[]> backendBase() { return copyBytes(backendBase); }
    public Map<String, ExtensionRelease> extensions() { return extensions; }
}
