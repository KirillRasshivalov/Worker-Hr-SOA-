package itmo.soa.workerhr.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

@Data
@JacksonXmlRootElement(localName = "coordinates")
public class CoordinatesPatch {

    @DecimalMin(value = "-250", inclusive = false)
    private Double x;

    private Float y;
}
