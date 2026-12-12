package portfolio.bootstrap

import portfolio.chatbot.application.KnowledgeSource
import portfolio.chatbot.domain.KnowledgeDocument
import portfolio.core.Markdown
import portfolio.page.application.PageUseCases
import portfolio.post.application.PostUseCases
import portfolio.profile.application.ProfileUseCases
import portfolio.projects.application.ProjectUseCases

/**
 * Adapter for the chatbot's `KnowledgeSource` port: translates every other module's content into
 * knowledge documents. This is the only code that knows both the chatbot and the content modules.
 */
final class SiteKnowledgeSource(profile: ProfileUseCases, pages: PageUseCases, projects: ProjectUseCases, posts: PostUseCases)
    extends KnowledgeSource:

  private def plain(md: String) = Markdown.toPlainText(md)

  def documents(): List[KnowledgeDocument] =
    val resumeDocs = profile.resume().toOption.toList.flatMap { r =>
      val p = r.profile
      val overview = KnowledgeDocument("profile", "owner", s"About ${p.fullName}", Some("/"),
        List(
          Some(s"${p.fullName} – ${p.headline}."),
          p.tagline,
          p.location.map(l => s"Based in $l."),
          p.email.map(e => s"Email: $e"),
          p.githubUrl.map(g => s"GitHub: $g"),
          p.linkedinUrl.map(l => s"LinkedIn: $l"),
          Some(plain(p.summaryMd)),
          Option.when(p.goals.nonEmpty)("Career goals: " + p.goals.mkString(" "))
        ).flatten.mkString("\n\n"))
      val exp = r.experience.map { e =>
        val items = e.items.map(i => s"- ${i.title}: ${plain(i.detailMd)}").mkString("\n")
        KnowledgeDocument("experience", e.id.toString, s"${e.role} at ${e.organization} (${e.periodLabel})", Some("/#experience"),
          s"${p.fullName} worked as ${e.role} at ${e.organization}${e.location.fold("")(l => s", $l")}, ${e.periodLabel}" +
            (if e.isCurrent then " (current job)." else ".") + "\n\n" + plain(e.summaryMd) + (if items.nonEmpty then "\n\nProjects:\n" + items else ""))
      }
      val edu = r.education.zipWithIndex.map { case (e, i) =>
        KnowledgeDocument("education", i.toString, s"${e.degree} – ${e.institution} (${e.periodLabel})", Some("/#education"),
          s"${p.fullName} studied ${e.degree} at ${e.institution}, ${e.periodLabel}.\n\n${plain(e.detailsMd)}")
      }
      val skills = KnowledgeDocument("skills", "all", s"${p.fullName}'s technical skills", Some("/#skills"),
        r.skills.map(c => s"${c.name}: ${c.skills.mkString(", ")}.").mkString("\n"))
      overview :: skills :: exp ::: edu
    }
    val projectDocs = projects.list(None, None).map { pr =>
      KnowledgeDocument("project", pr.slug, s"Project: ${pr.name}", Some(s"/projects/${pr.slug}"),
        List(
          Some(s"${pr.name} (${pr.repoUrl}) – ${pr.tagline}"),
          Some(s"Category: ${pr.category}. Language: ${pr.primaryLanguage.getOrElse("n/a")}."),
          pr.context.map(c => s"Context: $c."), pr.periodLabel.map(p => s"Period: $p."), pr.myRole.map(r => s"Phuoc's role: $r."),
          Option.when(pr.isFork)("This repository is a fork used as a study reference."),
          Some(plain(pr.summaryMd)),
          Option.when(pr.highlights.nonEmpty)("Highlights: " + pr.highlights.mkString("; ") + "."),
          Option.when(pr.tags.nonEmpty)("Technologies: " + pr.tags.map(_.name).mkString(", ") + ".")
        ).flatten.mkString("\n\n"))
    }
    val postDocs = posts.published(None).map { p =>
      KnowledgeDocument("post", p.slug, s"Article: ${p.title}", Some(s"/posts/${p.slug}"),
        s"${p.title}. ${p.excerpt}\n\n${plain(p.bodyMd)}")
    }
    val pageDocs = pages.all().map { pg =>
      KnowledgeDocument("page", pg.slug, s"Page: ${pg.title}", Some(if pg.slug == "home" then "/" else s"/${pg.slug}"),
        (pg.subtitle.toList :+ plain(pg.bodyMd)).mkString("\n\n"))
    }
    resumeDocs ::: projectDocs ::: postDocs ::: pageDocs
