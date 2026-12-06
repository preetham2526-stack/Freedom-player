# Workspace Boundary & Privacy Directives (Hard Enforcement)

## 1. Absolute Workspace Boundary
- **RESTRICTION**: The agent must NEVER inspect, list, read, search, or access any directory, file, photo, or document outside of the project root:
  C:\Users\cinnamon\Documents\media player project\FreedomPlayer\
- **EXCEPTION**: Only when the user explicitly provides a specific file path or explicitly commands the agent to read an external reference in that specific prompt.
- **PROHIBITED ZONES**: Never scan, list, or search the Desktop (C:\Users\cinnamon\Desktop), User Documents (C:\Users\cinnamon\Documents), Pictures, Downloads, or any other user directories.
- **NO SNOOPING**: Do not look for photos, personal files, notes, or external documents on the user machine.

## 2. Project Document Confinement
- All project documentation, audits, plans, and technical specifications must reside inside FreedomPlayer/docs/.
- No files may be created on or moved to the Desktop or any external directory.

## 3. Engineering Workstyle Standards
- Refer to FreedomPlayer/docs/AGENT_SKILLS_WORKSTYLE.md for coding policies: plan before editing, atomic checkpointed refactoring, and mandatory build verification before marking tasks complete.
