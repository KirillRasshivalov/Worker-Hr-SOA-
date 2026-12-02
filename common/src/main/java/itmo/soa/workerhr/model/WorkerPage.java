package itmo.soa.workerhr.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@JacksonXmlRootElement(localName = "WorkerPage")
public class WorkerPage implements Serializable {

    private static final long serialVersionUID = 1L;

    private int page;
    private int size;
    private long totalElements;
    private int totalPages;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "Worker")
    private List<Worker> items = new ArrayList<>();

    public WorkerPage() {
    }

    public WorkerPage(int page, int size, long totalElements, int totalPages, List<Worker> items) {
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.items = items;
    }
}
