package bi.lv.pv.controller.rest;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.service.LineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Line", description = "Līnijas servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class LineRestController extends BaseRestController{

    @Autowired
    private LineService lineService;

    @GetMapping("/lines")
    @Operation(
            summary = "Atgriež visas līnijas"
    )
    public JsonViewsPublic.Lines getAllLines(){
        return new JsonViewsPublic.Lines(lineService.findAll());
    }
}
