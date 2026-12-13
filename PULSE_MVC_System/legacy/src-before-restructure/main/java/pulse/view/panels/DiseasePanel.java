package pulse.view.panels;

import pulse.controller.DiseaseController;
import pulse.model.entity.Domain.Disease;
import pulse.model.entity.Domain.Role;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Disease information directory; administrator can add or edit its records. */
public final class DiseasePanel extends PanelBase {
    private final DiseaseController controller=new DiseaseController();
    private final JTextField search=Ui.field(20),id=Ui.field(8),name=Ui.field(20),specialty=Ui.field(20),treatment=Ui.field(24);
    private final JTextArea symptoms=Ui.area(2,24),causes=Ui.area(2,24),description=Ui.area(3,24);
    private final DefaultTableModel model=Ui.tableModel("ID","Disease","Related specialty","Symptoms","Treatment");
    private final JTable table=Ui.table(model);
    private List<Disease> records=new ArrayList<>();
    public DiseasePanel(pulse.model.entity.Domain.UserAccount user){
        super(user,"Disease information",user.role()==Role.ADMIN?"Maintain the searchable disease catalogue used in diagnosis records.":"Search disease information and common symptoms.");
        JPanel filter=Ui.card("Search catalogue");JPanel filterRow=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));filterRow.setOpaque(false);filterRow.add(new javax.swing.JLabel("Name, symptom or specialty"));filterRow.add(search);javax.swing.JButton find=Ui.primary("Search");find.addActionListener(event->refresh());filterRow.add(find);filter.add(filterRow,BorderLayout.CENTER);
        JPanel body=new JPanel(new BorderLayout(0,10));body.setOpaque(false);body.add(filter,BorderLayout.NORTH);
        if(user.role()==Role.ADMIN){
            JScrollPane editorScroll=new JScrollPane(buildEditor(),JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            editorScroll.setBorder(null);
            editorScroll.getVerticalScrollBar().setUnitIncrement(18);
            JPanel recordsPanel=Ui.card("Catalogue results");
            recordsPanel.add(new JScrollPane(table),BorderLayout.CENTER);
            JSplitPane editorAndResults=new JSplitPane(JSplitPane.VERTICAL_SPLIT,editorScroll,recordsPanel);
            editorAndResults.setResizeWeight(0.55);
            editorAndResults.setOneTouchExpandable(true);
            editorAndResults.setContinuousLayout(true);
            editorAndResults.setDividerSize(9);
            editorAndResults.setBorder(null);
            editorAndResults.setDividerLocation(0.55);
            body.add(editorAndResults,BorderLayout.CENTER);
        }else{
            JPanel list=Ui.card("Disease records");list.add(new JScrollPane(table),BorderLayout.CENTER);
            body.add(list,BorderLayout.CENTER);
        }
        table.getSelectionModel().addListSelectionListener(event->{if(!event.getValueIsAdjusting())fillSelected();});
        form.bind("diseaseId",id);form.bind("diseaseName",name);form.bind("symptoms",symptoms);form.bind("causes",causes);form.bind("description",description);form.bind("treatment",treatment);form.bind("specialty",specialty);
        setContent(body);refresh();
    }
    private java.awt.Component buildEditor(){JPanel card=Ui.card("Add or edit disease");JPanel fields=Ui.grid();Ui.row(fields,0,"Record ID (blank for new)",id);Ui.row(fields,1,"Disease name",name);Ui.row(fields,2,"Related specialty",specialty);Ui.row(fields,3,"Symptoms",new JScrollPane(symptoms));Ui.row(fields,4,"Possible causes",new JScrollPane(causes));Ui.row(fields,5,"Description",new JScrollPane(description));Ui.row(fields,6,"Treatment information",new JScrollPane(treatment));card.add(fields,BorderLayout.CENTER);javax.swing.JButton save=Ui.primary("Save disease");save.addActionListener(event->save());javax.swing.JButton clear=Ui.secondary("New record");clear.addActionListener(event->clear());card.add(Ui.actions(save,clear),BorderLayout.SOUTH);return card;}
    private void refresh(){load(()->controller.search(user,search.getText()),rows->{records=rows;model.setRowCount(0);for(Disease d:rows)model.addRow(new Object[]{d.id(),d.name(),d.specialty(),d.symptoms(),d.treatment()});setStatus(rows.size()+" disease record(s).",false);},"Searching disease information…");}
    private void fillSelected(){int row=table.getSelectedRow();if(row<0)return;Disease d=records.get(table.convertRowIndexToModel(row));if(user.role()==Role.ADMIN){id.setText(Long.toString(d.id()));name.setText(d.name());specialty.setText(d.specialty());symptoms.setText(d.symptoms());causes.setText(d.causes());description.setText(d.description());treatment.setText(d.treatment());}}
    private void save(){load(()->controller.save(user,id.getText(),name.getText(),symptoms.getText(),causes.getText(),description.getText(),treatment.getText(),specialty.getText()),saved->{id.setText(Long.toString(saved));setStatus("Disease #"+saved+" saved and available in diagnosis.",false);refresh();},"Validating and saving disease record…");}
    private void clear(){table.clearSelection();id.setText("");name.setText("");specialty.setText("");symptoms.setText("");causes.setText("");description.setText("");treatment.setText("");}
}
