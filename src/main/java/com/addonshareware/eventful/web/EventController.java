package com.addonshareware.eventful.web;

import com.addonshareware.eventful.model.*;
import com.addonshareware.eventful.repo.*;
import com.addonshareware.eventful.service.UploadService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class EventController {
    private final OrganizationRepository organizations; private final EventRepository events; private final TicketRepository tickets;
    private final RegistrationRepository registrations; private final ObjectMapper json; private final UploadService uploads;
    private static final TypeReference<List<Map<String,Object>>> MAP_LIST=new TypeReference<>(){};
    public EventController(OrganizationRepository organizations,EventRepository events,TicketRepository tickets,RegistrationRepository registrations,ObjectMapper json,UploadService uploads) {
        this.organizations=organizations; this.events=events; this.tickets=tickets; this.registrations=registrations; this.json=json; this.uploads=uploads;
    }
    @GetMapping("/dashboard") public String dashboard(HttpSession session,Model model) {
        if(AuthController.requireLogin(session)!=null)return "redirect:/login";
        Organization org=AuthController.current(session,organizations); List<Event> list=events.findByOrganizationIdOrderByEventDateAsc(org.id);
        long total=list.stream().mapToLong(e->registrations.countByEventId(e.id)).sum();
        long active=list.stream().filter(e->e.published&&!e.closed&&(e.eventDate==null||!e.eventDate.isBefore(LocalDate.now()))).count();
        Map<Long,Long> registrationCounts=new HashMap<>();list.forEach(e->registrationCounts.put(e.id,registrations.countByEventId(e.id)));
        model.addAttribute("org",org); model.addAttribute("events",list); model.addAttribute("totalEvents",list.size()); model.addAttribute("activeEvents",active); model.addAttribute("totalRegistrations",total);
        model.addAttribute("registrationCounts",registrationCounts);model.addAttribute("recent",registrations.findTop6ByEventOrganizationIdOrderByCreatedAtDesc(org.id));
        model.addAttribute("today",LocalDate.now()); return "dashboard";
    }
    @GetMapping("/event/new") public String newEvent(HttpSession session,Model model) {
        if(AuthController.requireLogin(session)!=null)return "redirect:/login";
        model.addAttribute("event",new Event()); model.addAttribute("tickets",List.of());
        model.addAttribute("sectionsJson","[{'title':'About the event','body':''},{'title':'Schedule','body':''},{'title':'Speakers & guests','body':''},{'title':'Venue details','body':''},{'title':'FAQs','body':''},{'title':'Contact information','body':''}]".replace('\'','"'));
        model.addAttribute("fieldsJson","[{\"label\":\"Full name\",\"type\":\"text\",\"required\":true},{\"label\":\"Email address\",\"type\":\"email\",\"required\":true},{\"label\":\"Phone number\",\"type\":\"phone\",\"required\":false}]");
        model.addAttribute("ticketsJson","[{\"name\":\"General\",\"quantity\":100}]"); model.addAttribute("org",AuthController.current(session,organizations)); return "builder";
    }
    @GetMapping("/event/edit/{id}") public String edit(@PathVariable Long id,HttpSession session,Model model,RedirectAttributes flash) {
        if(AuthController.requireLogin(session)!=null)return "redirect:/login";
        Event e=owned(id,session); if(e==null){flash.addFlashAttribute("error","Event not found.");return "redirect:/dashboard";}
        try { model.addAttribute("event",e); model.addAttribute("org",e.organization); model.addAttribute("tickets",tickets.findByEventIdOrderById(e.id));
            model.addAttribute("sectionsJson",e.sectionsJson); model.addAttribute("fieldsJson",e.fieldsJson); model.addAttribute("ticketsJson",ticketJson(tickets.findByEventIdOrderById(e.id))); return "builder"; }
        catch(Exception ex){flash.addFlashAttribute("error","Could not load this event builder.");return "redirect:/manage/"+id;}
    }
    private String ticketJson(List<Ticket> rows)throws Exception {
        List<Map<String,Object>> out=new ArrayList<>(); for(Ticket t:rows)if(t.active){Map<String,Object> m=new LinkedHashMap<>();m.put("id",t.id);m.put("name",t.name);m.put("quantity",t.quantity);out.add(m);} return json.writeValueAsString(out);
    }
    @PostMapping("/event/save") public String save(@RequestParam Map<String,String> p,@RequestParam(required=false) MultipartFile bannerFile,HttpSession session,RedirectAttributes flash) {
        if(AuthController.requireLogin(session)!=null)return "redirect:/login";
        Organization org=AuthController.current(session,organizations); Event e=null; String id=p.getOrDefault("eventId","");
        if(!id.isBlank()){try{e=owned(Long.valueOf(id),session);}catch(Exception ignored){} if(e==null){flash.addFlashAttribute("error","Event not found.");return "redirect:/dashboard";}}
        if(p.getOrDefault("name","").isBlank()||p.getOrDefault("eventDate","").isBlank()){flash.addFlashAttribute("error","Event name and date are required.");return e==null?"redirect:/event/new":"redirect:/event/edit/"+e.id;}
        try {
            List<Map<String,Object>> sectionList=json.readValue(p.get("sectionsJson"),MAP_LIST), fieldList=json.readValue(p.get("fieldsJson"),MAP_LIST), ticketList=json.readValue(p.get("ticketsJson"),MAP_LIST);
            if(fieldList.isEmpty()||ticketList.isEmpty())throw new IllegalArgumentException("Add fields and ticket categories.");
            boolean hasName=fieldList.stream().anyMatch(f->String.valueOf(f.getOrDefault("label","")).toLowerCase().contains("name")&&Boolean.TRUE.equals(f.get("required")));
            boolean hasEmail=fieldList.stream().anyMatch(f->String.valueOf(f.getOrDefault("label","")).toLowerCase().contains("email")&&"email".equals(f.get("type"))&&Boolean.TRUE.equals(f.get("required")));
            if(!hasName||!hasEmail)throw new IllegalArgumentException("Keep required Full name and Email address fields in the form.");
            for(Map<String,Object> t:ticketList)if(String.valueOf(t.getOrDefault("name","")).isBlank()||Integer.parseInt(String.valueOf(t.getOrDefault("quantity",0)))<1)throw new IllegalArgumentException("Ticket names and quantities are required.");
            if(e==null){e=new Event(); e.organization=org; e.slug=uniqueSlug(p.get("name"));}
            e.name=p.get("name").trim(); e.description=p.getOrDefault("description",""); e.category=p.getOrDefault("category","");
            e.eventDate=LocalDate.parse(p.get("eventDate")); e.startTime=parseTime(p.get("startTime")); e.endTime=parseTime(p.get("endTime"));
            e.venue=p.getOrDefault("venue",""); e.mode=p.getOrDefault("mode","offline"); e.organizer=p.getOrDefault("organizer",""); e.contact=p.getOrDefault("contact","");
            e.registrationStart=parseDate(p.get("registrationStart")); e.registrationEnd=parseDate(p.get("registrationEnd")); e.theme=p.getOrDefault("theme","#5948d6");
            if(!p.getOrDefault("bannerUrl","").isBlank())e.banner=p.get("bannerUrl"); String saved=uploads.save(bannerFile); if(saved!=null)e.banner=saved;
            e.logo=p.getOrDefault("logoUrl",e.logo==null?"":e.logo); e.sectionsJson=json.writeValueAsString(sectionList); e.fieldsJson=json.writeValueAsString(fieldList); e=events.save(e);
            List<Ticket> old=tickets.findByEventIdOrderById(e.id); old.forEach(t->t.active=false); tickets.saveAll(old);
            for(Map<String,Object> spec:ticketList){Ticket t=null;Object ticketId=spec.get("id"); if(ticketId!=null){try{t=old.stream().filter(x->x.id.equals(Long.valueOf(String.valueOf(ticketId)))).findFirst().orElse(null);}catch(Exception ignored){}}
                if(t==null)t=new Ticket(); t.event=e;t.name=String.valueOf(spec.get("name")).trim();t.quantity=Integer.parseInt(String.valueOf(spec.get("quantity")));t.active=true;tickets.save(t);}
            return "redirect:/manage/"+e.id;
        } catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());return e==null?"redirect:/event/new":"redirect:/event/edit/"+e.id;}
        catch(Exception ex){flash.addFlashAttribute("error","Could not save the event. Check dates, form fields, and ticket categories.");return e==null?"redirect:/event/new":"redirect:/event/edit/"+e.id;}
    }
    private LocalDate parseDate(String s){return s==null||s.isBlank()?null:LocalDate.parse(s);} private LocalTime parseTime(String s){return s==null||s.isBlank()?null:LocalTime.parse(s);}
    private String uniqueSlug(String name){String base=name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");if(base.isBlank())base="event";base=base.substring(0,Math.min(55,base.length()));String s=base;int n=2;while(events.existsBySlug(s))s=base+"-"+n++;return s;}
    private Event owned(Long id,HttpSession session){Organization o=AuthController.current(session,organizations);return o==null?null:events.findByIdAndOrganizationId(id,o.id).orElse(null);}
    @GetMapping("/manage/{id}") public String manage(@PathVariable Long id,@RequestParam(defaultValue="")String q,@RequestParam(required=false)Long ticket,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate start,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate end,HttpSession session,Model model,RedirectAttributes flash) {
        if(AuthController.requireLogin(session)!=null)return "redirect:/login"; Event e=owned(id,session);if(e==null){flash.addFlashAttribute("error","Event not found.");return "redirect:/dashboard";}
        List<Ticket> cats=tickets.findByEventIdOrderById(id).stream().filter(t->t.active).toList(); List<Registration> all=registrations.findByEventIdOrderByCreatedAtDesc(id);
        List<Registration> filtered=all.stream().filter(r->q.isBlank()||(r.attendeeName.toLowerCase().contains(q.toLowerCase())||r.attendeeEmail.toLowerCase().contains(q.toLowerCase())||(r.attendeePhone!=null&&r.attendeePhone.contains(q))))
            .filter(r->ticket==null||(r.ticket!=null&&r.ticket.id.equals(ticket))).filter(r->start==null||!r.createdAt.toLocalDate().isBefore(start)).filter(r->end==null||!r.createdAt.toLocalDate().isAfter(end)).toList();
        Map<Long,Map<String,Object>> answerMaps=new HashMap<>();for(Registration r:filtered)try{answerMaps.put(r.id,json.readValue(r.valuesJson,new TypeReference<Map<String,Object>>(){}));}catch(Exception ignored){}
        Map<Long,Long> sold=new HashMap<>();cats.forEach(t->sold.put(t.id,registrations.countByTicketId(t.id)));
        model.addAttribute("org",e.organization);model.addAttribute("event",e);model.addAttribute("tickets",cats);model.addAttribute("sold",sold);model.addAttribute("registrations",filtered);model.addAttribute("answers",answerMaps);model.addAttribute("total",all.size());
        model.addAttribute("remaining",cats.stream().mapToInt(t->Math.max(0,t.quantity+0-Math.toIntExact(sold.get(t.id)))).sum());model.addAttribute("q",q);model.addAttribute("selectedTicket",ticket);model.addAttribute("start",start);model.addAttribute("end",end);return "manage";
    }
    @PostMapping("/event/{id}/publish") public String publish(@PathVariable Long id,HttpSession session,RedirectAttributes flash){if(AuthController.requireLogin(session)!=null)return "redirect:/login";Event e=owned(id,session);if(e==null){flash.addFlashAttribute("error","Event not found.");return "redirect:/dashboard";}e.published=!e.published;events.save(e);return "redirect:/manage/"+id;}
    @PostMapping("/event/{id}/close") public String close(@PathVariable Long id,HttpSession session,RedirectAttributes flash){if(AuthController.requireLogin(session)!=null)return "redirect:/login";Event e=owned(id,session);if(e==null){flash.addFlashAttribute("error","Event not found.");return "redirect:/dashboard";}e.closed=!e.closed;events.save(e);return "redirect:/manage/"+id;}
    @PostMapping("/event/{id}/delete") public String delete(@PathVariable Long id,HttpSession session,RedirectAttributes flash){if(AuthController.requireLogin(session)!=null)return "redirect:/login";Event e=owned(id,session);if(e==null){flash.addFlashAttribute("error","Event not found.");return "redirect:/dashboard";}registrations.deleteByEventId(id);tickets.deleteByEventId(id);events.delete(e);return "redirect:/dashboard";}
    @GetMapping("/export/{id}") public ResponseEntity<byte[]> export(@PathVariable Long id,HttpSession session,RedirectAttributes flash){if(AuthController.requireLogin(session)!=null)return ResponseEntity.status(302).header("Location","/login").build();Event e=owned(id,session);if(e==null)return ResponseEntity.notFound().build();
        List<Registration> rows=registrations.findByEventIdOrderByCreatedAtDesc(id);LinkedHashSet<String> keys=new LinkedHashSet<>();for(Registration r:rows)try{keys.addAll(json.readValue(r.valuesJson,new TypeReference<Map<String,Object>>(){}).keySet());}catch(Exception ignored){}
        StringBuilder out=new StringBuilder("Registration ID,Name,Email,Phone,Ticket,Registered at");keys.forEach(k->out.append(',').append(csv(k)));out.append("\r\n");
        for(Registration r:rows){out.append(csv(r.code)).append(',').append(csv(r.attendeeName)).append(',').append(csv(r.attendeeEmail)).append(',').append(csv(r.attendeePhone)).append(',').append(csv(r.ticket==null?"":r.ticket.name)).append(',').append(csv(r.createdAt.toString()));Map<String,Object> vals=Map.of();try{vals=json.readValue(r.valuesJson,new TypeReference<Map<String,Object>>(){});}catch(Exception ignored){}for(String k:keys)out.append(',').append(csv(String.valueOf(vals.getOrDefault(k,""))));out.append("\r\n");}
        return ResponseEntity.ok().contentType(new MediaType("text","csv",StandardCharsets.UTF_8)).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=event-"+id+"-participants.csv").body(("\ufeff"+out).getBytes(StandardCharsets.UTF_8));
    }
    private String csv(String s){if(s==null)s="";return "\""+s.replace("\"","\"\"")+"\"";}
}
