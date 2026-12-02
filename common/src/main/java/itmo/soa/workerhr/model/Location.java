package itmo.soa.workerhr.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.Data;

import java.io.Serializable;

@Data
@JacksonXmlRootElement(localName = "location")
public class Location implements Serializable {

    private static final long serialVersionUID = 1L;

    private long x;
    private float y;
    private int z;
    private String name;
}
