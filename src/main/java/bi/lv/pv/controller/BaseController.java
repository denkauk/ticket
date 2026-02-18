package bi.lv.pv.controller;

import com.machinezoo.noexception.Exceptions;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.web.servlet.ModelAndView;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

public class BaseController {

    @Autowired
    protected HttpServletRequest request;

    enum FormType {
        NEW,
        EDIT
    }

    protected void setFormAttributes(final ModelAndView modelAndView, final FormType type) {
        modelAndView.addObject("type", type);
        var referrer = request.getParameter("referrer");
        if (StringUtils.isEmpty(referrer) && "GET".equals(request.getMethod())) {
            referrer = request.getHeader("referer");
        }
        modelAndView.addObject("referrer", referrer);
    }

    protected String getFormRedirect(final String defaultPath) {
        final var referrer = request.getParameter("referrer");
        if (StringUtils.isEmpty(referrer)) {
            return "redirect:" + defaultPath;
        }
        return "redirect:" + referrer;
    }

    protected String getReferrerRedirect(final String defaultPath) {
        final var referrer = request.getHeader("referer");
        if (StringUtils.isEmpty(referrer)) {
            return "redirect:" + defaultPath;
        }
        return "redirect:" + referrer;
    }

    protected void processSortAndSearch(final Pageable page, Map<String, String> search, final ModelAndView model){
        final var sortParam = processSearchSort(search);
        final var sizeParam = processSearchSize(search);

        var url = search.entrySet().stream()
                .map(Exceptions.sneak().function(term -> term.getKey() + '=' + URLEncoder.encode(term.getValue(), StandardCharsets.UTF_8)))
                .collect(Collectors.joining("&"));
        if (!StringUtils.isEmpty(sortParam)) {
            url += "&sort=" + sortParam;
        }

        if (!StringUtils.isEmpty(sizeParam)) {
            url += "&size=" + sizeParam;
        }

        model.addObject("search", search);
        model.addObject("searchUrl", url);

        final var sort = page.getSort().toList();
        model.addObject("size", page.getPageSize());
        if (sort.size() == 1) {
            model.addObject("sort", sort.get(0).getProperty());
            model.addObject("sortDirection", sort.get(0).getDirection().toString());
        }
    }

    protected String processSearchSort(final Map<String, String> search) {
        search.remove("page");
        search.remove("size");
        search.remove("lang");
        search.remove("_csrf"); /* csrf token included in to GET request?? */
        return search.remove("sort");
    }

    protected String processSearchSize(final Map<String, String> search) {
        search.remove("page");
        search.remove("sort");
        search.remove("lang");
        search.remove("_csrf"); /* csrf token included in to GET request?? */
        return search.remove("size");
    }
}
