package com.software.dev.controller;

import com.software.dev.entity.EnvVariable;
import com.software.dev.service.EnvVariableService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 环境变量管理页面（值加密存储，页面仅显示掩码）。
 */
@Slf4j
@Controller
public class EnvPageController {

    private final EnvVariableService envVariableService;

    public EnvPageController(EnvVariableService envVariableService) {
        this.envVariableService = envVariableService;
    }

    @GetMapping("/env")
    public String page(Model model) {
        fill(model, null, null);
        return "env";
    }

    @GetMapping("/web/env/list")
    public String list(Model model) {
        fill(model, null, null);
        return "fragments/env-list :: table";
    }

    @GetMapping("/web/env/new")
    public String createForm(Model model) {
        EnvVariable variable = new EnvVariable();
        variable.setEnabled(true);
        model.addAttribute("variable", variable);
        return "fragments/env-form :: modalContent";
    }

    @GetMapping("/web/env/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        EnvVariable variable = envVariableService.findMaskedById(id);
        model.addAttribute("variable", variable != null ? variable : new EnvVariable());
        return "fragments/env-form :: modalContent";
    }

    @PostMapping("/web/env/save")
    public String save(@ModelAttribute EnvVariable form, Model model) {
        try {
            envVariableService.save(form);
            fill(model, "环境变量保存成功", "success");
            model.addAttribute("closeModal", true);
        } catch (IllegalArgumentException e) {
            fill(model, e.getMessage(), "danger");
            model.addAttribute("closeModal", false);
        } catch (Exception e) {
            log.error("保存环境变量失败", e);
            fill(model, "保存失败，请稍后重试", "danger");
            model.addAttribute("closeModal", false);
        }
        return "fragments/env-list :: table";
    }

    @PostMapping("/web/env/{id}/toggle/{enabled}")
    public String toggle(@PathVariable String id, @PathVariable boolean enabled, Model model) {
        boolean ok = envVariableService.setEnabled(id, enabled);
        if (ok) {
            fill(model, enabled ? "环境变量已启用" : "环境变量已停用", "success");
        } else {
            fill(model, "环境变量不存在或操作失败", "danger");
        }
        return "fragments/env-list :: table";
    }

    @PostMapping("/web/env/{id}/delete")
    public String delete(@PathVariable String id, Model model) {
        boolean ok = envVariableService.deleteById(id);
        fill(model, ok ? "环境变量已删除" : "环境变量不存在或已删除", ok ? "success" : "danger");
        return "fragments/env-list :: table";
    }

    @PostMapping("/web/env/batch")
    public String batch(@RequestParam(value = "ids", required = false) List<String> ids,
                        @RequestParam String action,
                        Model model) {
        if (ids == null || ids.isEmpty()) {
            fill(model, "请先勾选环境变量", "warning");
            return "fragments/env-list :: table";
        }
        int processed = 0;
        for (String id : ids) {
            switch (action) {
                case "enable" -> { if (envVariableService.setEnabled(id, true)) processed++; }
                case "disable" -> { if (envVariableService.setEnabled(id, false)) processed++; }
                case "delete" -> { if (envVariableService.deleteById(id)) processed++; }
                default -> { /* 忽略未知操作 */ }
            }
        }
        String label = switch (action) {
            case "enable" -> "启用";
            case "disable" -> "停用";
            case "delete" -> "删除";
            default -> "处理";
        };
        fill(model, "批量" + label + "完成，共处理 " + processed + " 个环境变量", processed > 0 ? "success" : "warning");
        return "fragments/env-list :: table";
    }

    private void fill(Model model, String message, String messageType) {
        model.addAttribute("variables", envVariableService.findAllMasked());
        if (message != null) {
            model.addAttribute("message", message);
            model.addAttribute("messageType", messageType == null ? "success" : messageType);
        }
    }
}
