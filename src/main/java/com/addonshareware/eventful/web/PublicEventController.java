package com.addonshareware.eventful.web;

import com.addonshareware.eventful.model.*;
import com.addonshareware.eventful.repo.*;
import com.addonshareware.eventful.service.ConfirmationEmailService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.*;

@Controller
public class PublicEventController {
    private final EventRepository events; private final TicketRepository tickets; private final RegistrationRepository registrations;
    private final OrganizationRepository organizations; private final ObjectMapper json; private final ConfirmationEmailService email;
    private static final TypeReference<List<Map<String,Object>>> MAP_LIST=new TypeReference<>(){};
    public PublicEventController(EventRepository events,TicketRepository tickets,RegistrationRepository registrations,OrganizationRepository organizations,ObjectMapper json,ConfirmationEmailService email){this.events=events;this.tickets=tickets;this.registrations=registrations;this.organizations=organizations;this.json=json;this.email=email;}
    @GetMapping("/event/{slug}") public String publicPage(@PathVariable String slug,Model model){Event e=events.findBySlug(slug).filter(x->x.published).orElse(null);if(e==null)return "unavailable";return show(e,false,model);}
    @GetMapping("/preview/{id}") public String preview(@PathVariable Long id,HttpSession session,Model model,RedirectAttributes flash){if(AuthController.requireLogin(session)!=null)return "redirect:/login";Organization org=AuthController.current(session,organizations);Event e=events.findByIdAndOrganizationId(id,org.id).orElse(null);if(e==null){flash.addFlashAttribute("error","Event not found.");return "redirect:/dashboard";}return show(e,true,model);}
    private String show(Event e,boolean preview,Model model){
        try {
            List<Map<String,Object>> fields=json.readValue(e.fieldsJson,MAP_LIST), sections=json.readValue(e.sectionsJson,MAP_LIST);
            List<Map<String,Object>> ticketViews=new ArrayList<>();int remaining=0;
            for(Ticket t:tickets.findByEventIdAndActiveTrueOrderById(e.id)){long sold=registrations.countByTicketId(t.id);int seats=Math.max(0,t.quantity-Math.toIntExact(sold));remaining+=seats;Map<String,Object> v=new LinkedHashMap<>();v.put("id",t.id);v.put("name",t.name);v.put("quantity",t.quantity);v.put("sold",sold);v.put("remaining",seats);ticketViews.add(v);}
            boolean open=!preview&&!e.closed&&remaining>0&&(e.registrationStart==null||!LocalDate.now().isBefore(e.registrationStart))&&(e.registrationEnd==null||!LocalDate.now().isAfter(e.registrationEnd));
            model.addAttribute("event",e);model.addAttribute("org",e.organization);model.addAttribute("fields",fields);model.addAttribute("sections",sections);model.addAttribute("tickets",ticketViews);model.addAttribute("remaining",remaining);model.addAttribute("registrationOpen",open);model.addAttribute("preview",preview);return "public-event";
        }catch(Exception ex){return "unavailable";}
    }
    @PostMapping("/register") @Transactional public synchronized String register(@RequestParam MultiValueMap<String,String> form,Model model,RedirectAttributes flash){
        long eventId=parseLong(form.getFirst("eventId"));Event e=events.findById(eventId).filter(x->x.published).orElse(null);if(e==null)return "unavailable";
        LocalDate today=LocalDate.now();if(e.closed||(e.registrationStart!=null&&today.isBefore(e.registrationStart))||(e.registrationEnd!=null&&today.isAfter(e.registrationEnd)))return "registration-closed";
        long ticketId=parseLong(form.getFirst("ticketId"));Ticket ticket=tickets.findById(ticketId).filter(t->t.event.id.equals(e.id)&&t.active).orElse(null);
        if(ticket==null||registrations.countByTicketId(ticket.id)>=ticket.quantity)return "registration-closed";
        try {
            List<Map<String,Object>> fields=json.readValue(e.fieldsJson,MAP_LIST);Map<String,Object> answers=new LinkedHashMap<>();List<String> errors=new ArrayList<>();String attendeeName="",attendeeEmail="",attendeePhone="";
            for(int i=0;i<fields.size();i++){
                Map<String,Object> field=fields.get(i);String label=String.valueOf(field.getOrDefault("label","Field"));String type=String.valueOf(field.getOrDefault("type","text"));List<String> raw=form.get("custom_"+i);String value=raw==null?"":String.join(", ",raw).trim();boolean required=Boolean.TRUE.equals(field.get("required"));
                if(required&&value.isBlank())errors.add(label+" is required.");
                if("email".equals(type)&&!value.isBlank()&&!value.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))errors.add("Enter a valid email address.");
                if("phone".equals(type)&&!value.isBlank()&&!value.matches("^[+()0-9 .-]{7,20}$"))errors.add("Enter a valid phone number.");
                if(label.toLowerCase(Locale.ROOT).contains("name"))attendeeName=value;
                if(label.toLowerCase(Locale.ROOT).contains("email"))attendeeEmail=value;
                if(label.toLowerCase(Locale.ROOT).contains("phone"))attendeePhone=value;
                answers.put(label,value);
            }
            if(attendeeName.isBlank())errors.add("A required name field is needed.");
            if(attendeeEmail.isBlank()||!attendeeEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))errors.add("A valid email field is needed.");
            if(!errors.isEmpty()){model.addAttribute("errors",errors);model.addAttribute("event",e);return "registration-errors";}
            Registration r=new Registration();r.event=e;r.ticket=ticket;r.attendeeName=attendeeName;r.attendeeEmail=attendeeEmail;r.attendeePhone=attendeePhone;r.valuesJson=json.writeValueAsString(answers);r.code="EVT-"+UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT);registrations.save(r);email.send(r);
            model.addAttribute("registration",r);return "confirmed";
        }catch(Exception ex){flash.addFlashAttribute("error","Registration could not be completed. Please try again.");return "redirect:/event/"+e.slug;}
    }
    private long parseLong(String value){try{return Long.parseLong(value);}catch(Exception e){return -1;}}
}
