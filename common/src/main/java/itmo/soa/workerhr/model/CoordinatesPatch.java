package itmo.soa.workerhr.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

import java.io.Serializable;

@Data
@JacksonXmlRootElement(localName = "coordinates")
public class CoordinatesPatch implements Serializable {

    private static final long serialVersionUID = 1L;

    @DecimalMin(value = "-250", inclusive = false)
    private Double x;

    private Float y;
}
