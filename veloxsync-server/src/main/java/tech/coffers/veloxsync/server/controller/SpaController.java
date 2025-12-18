package tech.coffers.veloxsync.server.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * SPA fallback controller for Vue Router.
 * 
 * <p>
 * Forwards all non-API, non-static requests to index.html
 * to support client-side routing without 404 errors on refresh.
 */
@Controller
public class SpaController {

    /**
     * Forward all paths to index.html for SPA routing.
     * Excludes paths with file extensions (static assets) and API paths.
     */
    @RequestMapping(value = "/{path:[^\\.]*}")
    public String forward() {
        return "forward:/index.html";
    }

    /**
     * Handle nested SPA routes (e.g., /monitor/1).
     */
    @RequestMapping(value = "/{path:[^\\.]*}/{subpath:[^\\.]*}")
    public String forwardNested() {
        return "forward:/index.html";
    }
}
