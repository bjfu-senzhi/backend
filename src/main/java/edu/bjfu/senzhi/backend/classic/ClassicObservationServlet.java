package edu.bjfu.senzhi.backend.classic;

import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.config.AuthInterceptor;
import edu.bjfu.senzhi.backend.module.auth.service.UserQueryService;
import org.springframework.web.context.support.WebApplicationContextUtils;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** 原生 Servlet：GET 查询，POST 写入，复用 M1 登录会话。 */
@WebServlet("/classic/observations")
public class ClassicObservationServlet extends HttpServlet {
    private final ClassicObservationDao dao=new ClassicObservationDao();
    private static final String TOKEN="classicCsrf";
    private static final String COUNTER="classicVisitCount";
    @Override public void init() {
        synchronized(getServletContext()) {
            if(getServletContext().getAttribute(COUNTER)==null) getServletContext().setAttribute(COUNTER,new AtomicLong());
        }
    }
    // 原生 Servlet 不经过 Spring MVC 拦截器，因此这里显式核验当前账号。
    private LoginUser authenticate(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        HttpSession session=req.getSession(false);
        Object raw=session==null?null:session.getAttribute(AuthInterceptor.SESSION_USER_KEY);
        if(!(raw instanceof LoginUser)) { resp.sendError(401,"Please sign in first"); return null; }
        LoginUser old=(LoginUser)raw;
        UserQueryService users=WebApplicationContextUtils.getRequiredWebApplicationContext(getServletContext()).getBean(UserQueryService.class);
        LoginUser fresh=users.getLoginUser(old.getUserId());
        if(fresh==null || (old.getCredentialStamp()!=null && !old.getCredentialStamp().equals(fresh.getCredentialStamp()))) {
            session.removeAttribute(AuthInterceptor.SESSION_USER_KEY); resp.sendError(401,"Session expired"); return null;
        }
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY,fresh);
        return fresh;
    }
    private void render(HttpServletRequest req,HttpServletResponse resp,String page) throws ServletException,IOException {
        req.setAttribute("classicForward",Boolean.TRUE);
        req.getRequestDispatcher("/classic/"+page+".jsp").forward(req,resp);
    }
    private String keyword(HttpServletRequest req) {
        String q=req.getParameter("q"); return q==null?"":q.trim();
    }
    private int positive(String s,int fallback) { try { int n=Integer.parseInt(s); return n>0?n:fallback; } catch(Exception e) { return fallback; } }
    private long id(String s) { if(s==null || s.isEmpty()) return 0; long n=Long.parseLong(s); if(n<0) throw new IllegalArgumentException(); return n; }
    private int preference(HttpServletRequest req) {
        if(req.getCookies()!=null) for(Cookie c:req.getCookies()) if("classicPageSize".equals(c.getName())) return "20".equals(c.getValue())?20:10;
        return 10;
    }
    private void redirect(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        resp.sendRedirect(req.getContextPath()+"/classic/observations?q="+java.net.URLEncoder.encode(keyword(req),"UTF-8")+"&page="+positive(req.getParameter("page"),1));
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp) throws ServletException,IOException {
        LoginUser user=authenticate(req,resp); if(user==null)return;
        resp.setHeader("Cache-Control","no-store");
        HttpSession session=req.getSession();
        synchronized(session) { if(session.getAttribute(TOKEN)==null) session.setAttribute(TOKEN,UUID.randomUUID().toString()); }
        ((AtomicLong)getServletContext().getAttribute(COUNTER)).incrementAndGet();
        String q=keyword(req); if(q.length()>100){resp.sendError(400);return;}
        req.setAttribute("q",q); req.setAttribute("page",positive(req.getParameter("page"),1));
        try {
            if("edit".equals(req.getParameter("action"))) {
                long id=id(req.getParameter("id"));
                ClassicObservation bean=id==0?new ClassicObservation():dao.find(user.getUserId(),id);
                if(bean==null){resp.sendError(404);return;}
                req.setAttribute("observation",bean); render(req,resp,"edit"); return;
            }
            int size=preference(req); long total=dao.count(user.getUserId(),q);
            long pages=Math.max(1,(total+size-1)/size); long page=Math.min(pages,positive(req.getParameter("page"),1));
            req.setAttribute("records",dao.list(user.getUserId(),q,size,(page-1)*size));
            req.setAttribute("total",total); req.setAttribute("pages",pages); req.setAttribute("page",page); req.setAttribute("size",size);
            req.setAttribute("visits",((AtomicLong)getServletContext().getAttribute(COUNTER)).get());
            req.setAttribute("message",session.getAttribute("classicMessage")); session.removeAttribute("classicMessage");
            render(req,resp,"list");
        } catch(IllegalArgumentException e){resp.sendError(400);} catch(SQLException e){resp.sendError(500,"Classic database unavailable; check local setup");}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse resp) throws ServletException,IOException {
        req.setCharacterEncoding("UTF-8"); LoginUser user=authenticate(req,resp); if(user==null)return;
        HttpSession session=req.getSession(); Object token=session.getAttribute(TOKEN);
        if(token==null || !token.equals(req.getParameter("csrf"))){resp.sendError(403);return;}
        if(keyword(req).length()>100){resp.sendError(400);return;}
        String action=req.getParameter("action");
        try {
            if("preference".equals(action)) {
                String size="20".equals(req.getParameter("size"))?"20":"10";
                Cookie c=new Cookie("classicPageSize",size); c.setMaxAge(30*24*3600); c.setHttpOnly(true); c.setSecure(req.isSecure()); c.setPath(req.getContextPath()+"/classic"); resp.addCookie(c);
            } else if("save".equals(action)) {
                long id=id(req.getParameter("id")); String name=req.getParameter("speciesName"), note=req.getParameter("note");
                if(name==null || name.trim().isEmpty() || name.trim().length()>100 || note==null || note.trim().length()>500){resp.sendError(400,"Invalid observation fields");return;}
                if(!dao.save(user.getUserId(),new ClassicObservation(id,name.trim(),note.trim()))){resp.sendError(404);return;}
                session.setAttribute("classicMessage","保存成功");
            } else if("archive".equals(action)) {
                String[] ids=req.getParameterValues("ids"); if(ids==null || ids.length==0 || ids.length>20){resp.sendError(400);return;}
                Set<Long> unique=new LinkedHashSet<>(); for(String value:ids){long n=id(value);if(n==0)throw new IllegalArgumentException();unique.add(n);}
                int success=0; List<Long> failed=new ArrayList<>();
                for(long n:unique){try{if(dao.archive(user.getUserId(),n))success++;else failed.add(n);}catch(SQLException e){failed.add(n);}}
                session.setAttribute("classicMessage","归档成功 "+success+" 项；失败 "+failed.size()+" 项（不存在、无权限、已归档或数据库异常）："+failed);
            } else {resp.sendError(400);return;}
            redirect(req,resp);
        } catch(IllegalArgumentException e){resp.sendError(400);} catch(SQLException e){resp.sendError(500,"Classic database unavailable; check local setup");}
    }
}
