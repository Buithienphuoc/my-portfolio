export interface NavItem { slug: string; label: string; }

export interface Page {
  slug: string; navLabel: string; title: string; subtitle?: string; bodyMd: string;
  metaDescription?: string; navOrder: number; showInNav: boolean;
}

export interface Profile {
  fullName: string; headline: string; tagline?: string; location?: string; email?: string;
  githubUrl?: string; linkedinUrl?: string; avatarSlug?: string; avatarUrl?: string; summaryMd: string; goals: string[];
}
export interface ExperienceItem { title: string; detailMd: string; }
export interface Experience {
  id: number; kind: 'WORK' | 'LEADERSHIP' | 'ADDITIONAL'; organization: string; role: string; location?: string;
  periodLabel: string; startDate: string; endDate?: string; summaryMd: string; items: ExperienceItem[]; current: boolean;
}
export interface Education { institution: string; degree: string; periodLabel: string; startYear: number; endYear?: number; detailsMd: string; }
export interface SkillCategory { name: string; skills: string[]; }
export interface Award { title: string; issuer: string; periodLabel: string; detailsMd: string; imageUrl?: string; imageAlt?: string; }
export interface Resume { profile: Profile; experience: Experience[]; education: Education[]; skills: SkillCategory[]; awards: Award[]; }

export interface Tag { slug: string; name: string; }
export interface Project {
  slug: string; name: string; repoFullName: string; repoUrl: string; primaryLanguage?: string; category: string;
  context?: string; periodLabel?: string; myRole?: string; tagline: string; summaryMd: string;
  isFork: boolean; isFeatured: boolean; highlights: string[]; tags: Tag[];
}
export interface ProjectList { categories: string[]; projects: Project[]; }

export type PostStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
export interface Post {
  id: number; slug: string; title: string; excerpt: string; bodyMd?: string; coverSlug?: string; coverUrl?: string;
  status: PostStatus; publishedAt?: string; updatedAt: string; tags: Tag[]; readingMinutes: number;
}
export interface PostDraft {
  slug?: string; title: string; excerpt: string; bodyMd: string; coverSlug?: string; status: PostStatus; tags: string[];
}

export interface NewMessage { senderName: string; email: string; facebookUrl?: string; subject?: string; content: string; website?: string; }
export type MessageStatus = 'NEW' | 'READ' | 'ARCHIVED' | 'SPAM';
export interface GuestMessage {
  id: number; senderName: string; email: string; facebookUrl?: string; subject?: string; content: string;
  status: MessageStatus; createdAt: string; readAt?: string;
}

export interface SourceRef { title: string; url?: string; sourceType: string; }
export interface ChatAnswer { sessionId: string; answer: string; sources: SourceRef[]; trace: string[]; model?: string; latencyMs: number; }
export interface ChatTurn { role: 'USER' | 'ASSISTANT'; content: string; }
export interface KnowledgeStatus { chunks: number; embeddedChunks: number; chatModel: string; embeddingModel: string; modelReachable: boolean; }
export interface IndexReport { documents: number; chunks: number; embedded: number; reusedEmbeddings: number; embeddingModel?: string; error?: string; }

/** Error body returned by the API: field errors for 400, a message otherwise. */
export interface ApiError { error: string; message?: string; fields?: Record<string, string>; retryAfterSeconds?: number; }

export interface BookHighlight { label: string; formula?: string; person?: string; detailMd: string; }
export interface Book {
  slug: string; title: string; subtitle?: string; author: string; publishedYear?: number; localTitle?: string;
  summaryMd: string; takeawayMd: string; highlights: BookHighlight[];
}
export interface Hobby { slug: string; name: string; icon: string; tagline: string; bodyMd: string; books: Book[]; }
